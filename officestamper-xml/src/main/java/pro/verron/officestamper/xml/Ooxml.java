package pro.verron.officestamper.xml;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import pro.verron.officestamper.api.OfficeStamperException;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/// OOXML WordprocessingML constants and DOM helpers shared by the raw-XML provider.
public interface Ooxml {

    /// The WordprocessingML namespace.
    String W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";

    /// The `xml:` prefix namespace (for `xml:space`).
    String XML = "http://www.w3.org/XML/1998/namespace";

    /// The local name of the smart tag properties element (`w:smartTagPr`).
    String SMART_TAG_PR = "smartTagPr";

    /// Returns whether the node is a WordprocessingML element with the given local name.
    ///
    /// @param node the node to test
    /// @param local the expected WordprocessingML local name
    /// @return `true` when the node is a `w:`-namespaced element named `local`
    static boolean isW(Node node, String local) {
        return node.getNodeType() == org.w3c.dom.Node.ELEMENT_NODE
               && local.equals(node.getLocalName())
               && W.equals(node.getNamespaceURI());
    }

    /// Returns the value of the named WordprocessingML attribute.
    ///
    /// @param node the node carrying the attribute
    /// @param local the WordprocessingML attribute local name
    /// @return the attribute value
    /// @throws OfficeStamperException when the attribute is absent
    static String attr(Node node, String local) {
        var value = attrOrNull(node, local);
        if (value == null) throw new OfficeStamperException(
                "Missing required attribute 'w:%s'".formatted(local));
        return value;
    }

    /// Returns the value of the named WordprocessingML attribute, or `null` when absent.
    ///
    /// @param node the node carrying the attribute
    /// @param local the WordprocessingML attribute local name
    /// @return the attribute value, or `null` when the attribute is absent
    static @Nullable String attrOrNull(Node node, String local) {
        var item = node.getAttributes()
                       .getNamedItemNS(W, local);
        return item == null ? null : item.getNodeValue();
    }

    /// Returns the element children of the given node, in document order.
    ///
    /// @param node the parent node
    /// @return the element children of the node, in document order
    static List<org.w3c.dom.Element> elementChildren(Node node) {
        var out = new ArrayList<org.w3c.dom.Element>();
        for (var child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child.getNodeType() == org.w3c.dom.Node.ELEMENT_NODE)
                out.add((org.w3c.dom.Element) child);
        }
        return out;
    }

    /// Returns all descendants of the given node with the given WordprocessingML local name,
    /// in document order (the node itself included).
    ///
    /// @param root the root of the subtree to scan
    /// @param local the WordprocessingML local name to match
    /// @return the matching elements, in document order
    static List<org.w3c.dom.Element> descendants(Node root, String local) {
        var out = new ArrayList<org.w3c.dom.Element>();
        collect(root, local, out);
        return out;
    }

    private static void collect(Node node, String local, List<org.w3c.dom.Element> out) {
        if (isW(node, local)) out.add((org.w3c.dom.Element) node);
        for (var child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            collect(child, local, out);
        }
    }

    /// Creates a new `w:r` element holding a single `w:t` with the given text.
    ///
    /// @param dom the document to create the run in
    /// @param text the text of the run
    /// @return the created run
    static org.w3c.dom.Element newRun(Document dom, String text) {
        var r = dom.createElementNS(W, "w:r");
        r.appendChild(newText(dom, text));
        return r;
    }

    /// Creates a new `w:t` element with the given text, setting `xml:space="preserve"` when the
    /// text has leading or trailing whitespace.
    ///
    /// @param dom the document to create the element in
    /// @param text the text of the element
    /// @return the created `w:t` element
    static org.w3c.dom.Element newText(Document dom, String text) {
        var t = dom.createElementNS(W, "w:t");
        if (!text.equals(text.strip())) t.setAttributeNS(XML, "xml:space", "preserve");
        t.setTextContent(text);
        return t;
    }

    /// Creates a new `w:br` element.
    ///
    /// @param dom the document to create the element in
    /// @return the created `w:br` element
    static org.w3c.dom.Element newBr(Document dom) {
        return dom.createElementNS(W, "w:br");
    }

    /// Creates a new `w:p` element holding a single run with the given text.
    ///
    /// @param dom the document to create the paragraph in
    /// @param text the text of the paragraph's run
    /// @return the created paragraph
    static org.w3c.dom.Element newParagraph(Document dom, String text) {
        var p = dom.createElementNS(W, "w:p");
        p.appendChild(newRun(dom, text));
        return p;
    }

    /// Creates a new `officestamper` hook smart tag carrying the given `type` attribute and a run
    /// holding the given expression text.
    ///
    /// @param dom the document to create the smart tag in
    /// @param type the hook type stored in the smart tag properties
    /// @param expression the placeholder expression carried by the smart tag's run
    /// @return the created `w:smartTag` element
    static org.w3c.dom.Element newSmartTag(Document dom, String type, String expression) {
        var tag = dom.createElementNS(W, "w:smartTag");
        tag.setAttributeNS(W, "w:element", "officestamper");
        var pr = dom.createElementNS(W, "w:smartTagPr");
        var attr = dom.createElementNS(W, "w:attr");
        attr.setAttributeNS(W, "w:name", "type");
        attr.setAttributeNS(W, "w:val", type);
        pr.appendChild(attr);
        tag.appendChild(pr);
        tag.appendChild(newRun(dom, expression));
        return tag;
    }

    /// Re-parents the given node into the given document, importing it when it belongs to another
    /// document (the import is a deep copy).
    ///
    /// @param dom the document to re-parent the node into
    /// @param node the node to re-parent
    /// @return the node itself when already owned by the document, otherwise the imported copy
    static Node adopt(Document dom, Node node) {
        if (node.getOwnerDocument() == dom) return node;
        return dom.importNode(node, true);
    }

    /// Returns whether the given run is splittable around a text offset: it carries exactly one
    /// `w:t` and no other content-producing child (`w:tab`, `w:br`, `w:cr`).
    ///
    /// @param run the run to test
    /// @return `true` when the run carries exactly one `w:t` and no tab or break child
    static boolean isSplittableRun(org.w3c.dom.Element run) {
        var textCount = 0;
        for (var child = run.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (isW(child, "t")) textCount++;
            if (isW(child, "tab") || isW(child, "br") || isW(child, "cr")) return false;
            if (child.getNodeType() == org.w3c.dom.Node.TEXT_NODE) return false;
        }
        return textCount == 1;
    }

    /// Sets the text of a run's first `w:t`, creating the `w:t` when absent.
    ///
    /// @param dom the document owning the run
    /// @param run the run whose text is set
    /// @param text the new text of the run
    static void setRunText(Document dom, org.w3c.dom.Element run, String text) {
        for (var child = run.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (isW(child, "t")) {
                child.setTextContent(text);
                if (!text.equals(text.strip())) ((org.w3c.dom.Element) child).setAttributeNS(XML, "xml:space", "preserve");
                return;
            }
        }
        run.appendChild(newText(dom, text));
    }

    /// Applies run properties to a run: any existing `w:rPr` is replaced by a clone of the given
    /// one, inserted as the run's first child.
    ///
    /// @param dom the document owning the run
    /// @param run the run whose run properties are replaced
    /// @param rPr the run properties to clone onto the run
    static void applyRunProperties(Document dom, org.w3c.dom.Element run, org.w3c.dom.Element rPr) {
        var existing = findRPr(run);
        if (existing != null) run.removeChild(existing);
        var clone = (org.w3c.dom.Element) dom.importNode(rPr, true);
        if (run.getFirstChild() != null) run.insertBefore(clone, run.getFirstChild());
        else run.appendChild(clone);
    }

    /// Returns the first `w:rPr` child of the given run, or `null`.
    ///
    /// @param run the run to scan
    /// @return the run's `w:rPr` element, or `null` when the run carries none
    static org.w3c.dom.@Nullable Element findRPr(org.w3c.dom.Element run) {
        for (var child = run.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (isW(child, "rPr")) return (org.w3c.dom.Element) child;
        }
        return null;
    }

    /// Throws with a makeshift-provider message.
    ///
    /// @param message the unsupported-feature description
    /// @return a ready-to-throw [OfficeStamperException]
    static OfficeStamperException makeshift(String message) {
        return new OfficeStamperException(
                "The makeshift raw-XML provider does not support this: " + message);
    }
}
