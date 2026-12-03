package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.AnchoredComment;
import pro.verron.officestamper.api.Element;
import pro.verron.officestamper.api.Paragraph;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.jspecify.annotations.Nullable;

/// Raw-XML implementation of [AnchoredComment]: a `w:commentRangeStart`/`w:commentRangeEnd`
/// range with its `w:comment` object from the comments part. Also serves, in skeleton mode, as
/// the comment-shaped object dispatching comment processors on inline hook tags that have no
/// embedded comment range.
final class XmlAnchoredComment implements AnchoredComment {

    private final XmlPart part;
    private final org.w3c.dom.Element commentElement;
    private final org.w3c.dom.Node start;
    private final org.w3c.dom.Node end;
    private final org.w3c.dom.@Nullable Node reference;
    private final @Nullable Paragraph paragraph;

    private XmlAnchoredComment(
            XmlPart part,
            org.w3c.dom.Element commentElement,
            org.w3c.dom.Node start,
            org.w3c.dom.Node end,
            org.w3c.dom.@Nullable Node reference,
            @Nullable Paragraph paragraph
    ) {
        this.part = part;
        this.commentElement = commentElement;
        this.start = start;
        this.end = end;
        this.reference = reference;
        this.paragraph = paragraph;
    }

    /// Wraps a comment range resolved in the document (see [XmlHooks#resolve]).
    ///
    /// @param part the part owning the comment range
    /// @param commentElement the `w:comment` object of the range, from the comments part
    /// @param start the `w:commentRangeStart` marker of the range
    /// @param end the `w:commentRangeEnd` marker of the range
    /// @param reference the `w:commentReference` marker of the range, or `null` when absent
    XmlAnchoredComment(
            XmlPart part,
            org.w3c.dom.Element commentElement,
            org.w3c.dom.Node start,
            org.w3c.dom.Node end,
            org.w3c.dom.@Nullable Node reference
    ) {
        this(part, commentElement, start, end, reference, null);
    }

    /// Creates a detached comment skeleton for an inline hook tag: the markers are not attached
    /// to the document content; comment processors operate on the tag's own content through the
    /// anchored comment.
    ///
    /// @param part the part owning the hook tag
    /// @param tag the inline hook tag the skeleton is created for
    /// @return the detached comment skeleton anchored on the tag
    static XmlAnchoredComment skeleton(XmlPart part, XmlTag tag) {
        var dom = tag.node()
                     .getOwnerDocument();
        var commentElement = dom.createElementNS(Ooxml.W, "w:comment");
        commentElement.setAttributeNS(Ooxml.W, "w:id", "0");
        commentElement.setAttributeNS(Ooxml.W, "w:author", "officestamper");
        var p = dom.createElementNS(Ooxml.W, "w:p");
        var r = Ooxml.newRun(dom, tag.expression());
        p.appendChild(r);
        commentElement.appendChild(p);
        var start = dom.createElementNS(Ooxml.W, "w:commentRangeStart");
        start.setAttributeNS(Ooxml.W, "w:id", "0");
        var end = dom.createElementNS(Ooxml.W, "w:commentRangeEnd");
        end.setAttributeNS(Ooxml.W, "w:id", "0");
        return new XmlAnchoredComment(part, commentElement, start, end, null,
                tag.paragraph());
    }

    @Override
    public String id() {
        return Ooxml.attr(commentElement, "id");
    }

    @Override
    public String author() {
        // The w:author attribute is technically optional in OOXML; the api contract is non-null.
        var author = Ooxml.attrOrNull(commentElement, "author");
        return author == null ? "" : author;
    }

    @Override
    public String text() {
        return XmlElement.textOf(commentElement);
    }

    @Override
    public String expression() {
        var sb = new StringBuilder();
        for (var p : Ooxml.elementChildren(commentElement)) {
            if (Ooxml.isW(p, "p")) sb.append(XmlElement.textOf(p));
        }
        return sb.toString();
    }

    @Override
    public Paragraph paragraph() {
        if (paragraph != null) return paragraph;
        return XmlParagraph.enclosing(part, start);
    }

    @Override
    public Element startAnchor() {
        return new XmlElement(start, part);
    }

    @Override
    public Element endAnchor() {
        return new XmlElement(end, part);
    }

    @Override
    public List<Element> elements() {
        var parent = smallestCommonParent(start, end);
        if (parent == null) return List.of();
        var elements = new ArrayList<Element>();
        var startFound = false;
        var endFound = false;
        for (var child : Ooxml.elementChildren(parent)) {
            startFound = startFound || contains(child, start);
            if (startFound && !endFound) elements.add(new XmlElement(child, part));
            endFound = endFound || contains(child, end);
        }
        return List.copyOf(elements);
    }

    /// Fine-grained slice between the range markers: every run in document order strictly
    /// between the start and end markers (markers excluded), so a words-level removal empties
    /// paragraphs instead of deleting them.
    ///
    /// @return an iterator over the runs strictly between the range markers
    @Override
    public Iterator<Element> contentIterator() {
        var out = new ArrayList<Element>();
        var started = new boolean[] {false};
        walk(Ooxml.isW(start.getParentNode(), "p") ? start.getParentNode() : documentRoot(),
             node -> {
                 if (node == start) {
                     started[0] = true;
                     return;
                 }
                 if (node == end) {
                     started[0] = false;
                     return;
                 }
                 if (started[0] && Ooxml.isW(node, "r")) out.add(new XmlElement(node, part));
             });
        return List.copyOf(out)
                   .iterator();
    }

    private org.w3c.dom.Node documentRoot() {
        return part.contentRoot();
    }

    @Override
    public <T> T unwrap(Class<T> type) {
        if (type.isInstance(commentElement)) return type.cast(commentElement);
        if (type.isInstance(start)) return type.cast(start);
        if (type.isInstance(end)) return type.cast(end);
        if (type.isInstance(reference)) return type.cast(reference);
        throw new IllegalArgumentException("Cannot unwrap AnchoredComment as " + type.getName());
    }

    @Override
    public void delete() {
        var endParent = end.getParentNode();
        if (endParent != null) endParent.removeChild(end);
        var startParent = start.getParentNode();
        if (startParent != null) {
            startParent.removeChild(start);
            // A hook tag that only wrapped this comment's range start is now empty: drop it too.
            if (Ooxml.isW(startParent, "smartTag")
                && Ooxml.elementChildren(startParent)
                        .isEmpty()
                && startParent.getParentNode() != null) {
                startParent.getParentNode()
                           .removeChild(startParent);
            }
        }
        if (reference != null && reference.getParentNode() != null) {
            reference.getParentNode()
                     .removeChild(reference);
        }
    }

    @Override
    public void deleteFrom(Element element) {
        var id = id();
        var subtree = XmlElement.rawOf(element);
        for (var local : new String[] {"commentRangeStart", "commentRangeEnd", "commentReference"}) {
            for (var marker : Ooxml.descendants(subtree, local)) {
                if (id.equals(Ooxml.attrOrNull(marker, "id"))
                    && marker.getParentNode() != null) {
                    marker.getParentNode()
                          .removeChild(marker);
                }
            }
        }
    }

    /// Returns the smallest ancestor of `start` whose subtree contains `end`, or `null`.
    ///
    /// @param start the node whose ancestors are scanned
    /// @param end the node the ancestor's subtree must contain
    /// @return the smallest common ancestor, or `null` when `end` lies outside `start`'s tree
    private static org.w3c.dom.@Nullable Node smallestCommonParent(
            org.w3c.dom.Node start,
            org.w3c.dom.Node end
    ) {
        for (var parent = start.getParentNode(); parent != null; parent = parent.getParentNode()) {
            if (contains(parent, end)) return parent;
        }
        return null;
    }

    /// Returns whether the given node's subtree contains the other node.
    ///
    /// @param ancestor the candidate ancestor node
    /// @param node the node to find in the subtree
    /// @return `true` when `node` is the ancestor itself or one of its descendants
    private static boolean contains(org.w3c.dom.Node ancestor, org.w3c.dom.Node node) {
        if (ancestor == node) return true;
        for (var child = ancestor.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (contains(child, node)) return true;
        }
        return false;
    }

    private static void walk(org.w3c.dom.Node node, java.util.function.Consumer<org.w3c.dom.Node> consumer) {
        consumer.accept(node);
        for (var child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            walk(child, consumer);
        }
    }
}
