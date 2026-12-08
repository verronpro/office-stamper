package pro.verron.officestamper.xml;

import org.w3c.dom.Node;
import pro.verron.officestamper.api.Content;
import pro.verron.officestamper.api.Element;
import pro.verron.officestamper.api.RunProperties;

import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/// Raw-XML implementation of [Element]: a wrapper over an org.w3c.dom node of the part's DOM.
/// Equality is node identity: two elements wrapping the same node are the same element.
public class XmlElement implements Element {

    private final Node node;
    private final XmlPart part;

    /// Creates an element wrapping the given DOM node.
    ///
    /// @param node the raw DOM node to wrap
    /// @param part the part this element belongs to
    public XmlElement(Node node, XmlPart part) {
        this.node = node;
        this.part = part;
    }

    /// @return the raw DOM node this element wraps
    Node node() {
        return node;
    }

    /// @return the part this element belongs to
    XmlPart owner() {
        return part;
    }

    /// Returns the raw DOM node wrapped by the given element.
    ///
    /// @param element an spi element
    /// @return the raw DOM node the given element wraps
    /// @throws IllegalArgumentException when the element comes from another provider
    public static Node rawOf(Element element) {
        if (element instanceof XmlElement xmlElement) return xmlElement.node();
        throw new IllegalArgumentException("Element is not a raw-XML element: " + element.getClass()
                                                                                          .getName());
    }

    /// Returns the canonical textual rendering of a DOM node (WordprocessingML-aware).
    ///
    /// @param node the node whose canonical text is rendered
    /// @return the canonical text of the node
    public static String textOf(Node node) {
        var sb = new StringBuilder();
        collectText(node, sb);
        return sb.toString();
    }

    private static void collectText(Node node, StringBuilder sb) {
        if (Ooxml.isW(node, "t")) {
            sb.append(node.getTextContent());
            return;
        }
        if (Ooxml.isW(node, "tab")) {
            sb.append('\t');
            return;
        }
        if (Ooxml.isW(node, "br") || Ooxml.isW(node, "cr")) {
            sb.append('\n');
            return;
        }
        for (var child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            collectText(child, sb);
        }
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof XmlElement other && node == other.node;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(node);
    }

    @Override
    public String toString() {
        return text();
    }

    @Override
    public List<Element> children() {
        var out = new ArrayList<Element>();
        for (var child : Ooxml.elementChildren(node)) out.add(new XmlElement(child, part));
        return List.copyOf(out);
    }

    @Override
    public Content content() {
        return new XmlContent(node, part);
    }

    @Override
    public @Nullable Element parent() {
        var parentNode = node.getParentNode();
        if (parentNode instanceof org.w3c.dom.Element element) return new XmlElement(element, part);
        return null;
    }

    @Override
    public Element copy() {
        var clone = node.getOwnerDocument()
                        .importNode(node, true);
        return new XmlElement(clone, part);
    }

    @Override
    public String text() {
        return textOf(node);
    }

    @Override
    public void setText(String text) {
        if (Ooxml.isW(node, "t")) {
            node.setTextContent(text);
            return;
        }
        if (isRun()) {
            var run = (org.w3c.dom.Element) node;
            Ooxml.setRunText(node.getOwnerDocument(), run, text);
            return;
        }
        throw Ooxml.makeshift("setText on a " + node.getLocalName() + " element");
    }

    @Override
    public boolean isRun() {
        return Ooxml.isW(node, "r");
    }

    @Override
    public @Nullable RunProperties runProperties() {
        if (isRun()) {
            var rPr = Ooxml.findRPr((org.w3c.dom.Element) node);
            if (rPr != null) return new XmlRunProperties(rPr);
        }
        for (var child : children()) {
            var properties = child.runProperties();
            if (properties != null) return properties;
        }
        return null;
    }
}
