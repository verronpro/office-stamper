package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.Comment;
import pro.verron.officestamper.api.Content;
import pro.verron.officestamper.api.Element;
import pro.verron.officestamper.api.Insert;
import pro.verron.officestamper.api.OfficeStamperException;
import pro.verron.officestamper.api.Paragraph;
import pro.verron.officestamper.api.Table;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/// Raw-XML implementation of [Paragraph]: a `w:p` element of the part's DOM.
final class XmlParagraph implements Paragraph {

    private final XmlPart part;
    private final org.w3c.dom.Element p;

    XmlParagraph(XmlPart part, org.w3c.dom.Element p) {
        this.part = part;
        this.p = p;
    }

    /// Finds the `w:p` enclosing the given node, walking up the DOM tree.
    ///
    /// @param part the part owning the node
    /// @param node the node whose enclosing paragraph is found
    /// @return the paragraph enclosing the node
    /// @throws OfficeStamperException when the node lies in no paragraph
    static XmlParagraph enclosing(XmlPart part, org.w3c.dom.Node node) {
        for (var current = node; current != null; current = current.getParentNode()) {
            if (Ooxml.isW(current, "p")) return new XmlParagraph(part, (org.w3c.dom.Element) current);
        }
        throw new OfficeStamperException("Could not find an enclosing paragraph");
    }

    org.w3c.dom.Element p() {
        return p;
    }

    @Override
    public void replace(List<Element> toRemove, List<Element> toAdd) {
        var parent = p.getParentNode();
        if (parent == null) throw new OfficeStamperException(
                "The paragraph is not attached to its parent content");
        var content = new XmlContent(parent, part);
        var index = content.indexOf(new XmlElement(p, part));
        if (index < 0) throw new OfficeStamperException(
                "The paragraph is not attached to its parent content");
        content.addAll(index, toAdd);
        for (var element : toRemove) content.remove(element);
    }

    @Override
    public void remove() {
        var parent = p.getParentNode();
        if (parent == null) throw new OfficeStamperException(
                "The paragraph is not attached to its parent content");
        parent.removeChild(p);
    }

    @Override
    public void replace(String expression, Insert insert) {
        var text = asString();
        var index = text.indexOf(expression);
        if (index < 0) throw new OfficeStamperException(
                "The expression '%s' is not present in the paragraph".formatted(expression));
        XmlSplicer.replaceSpan(p, index, index + expression.length(), insert);
    }

    @Override
    public void replace(Element start, Element end, Insert insert) {
        var content = Ooxml.elementChildren(p);
        var fromIndex = indexContaining(content, XmlElement.rawOf(start));
        var toIndex = indexContaining(content, XmlElement.rawOf(end));
        if (fromIndex < 0) throw new OfficeStamperException(
                "The start element (" + start.text() + ") is not in the paragraph");
        if (toIndex < 0) throw new OfficeStamperException(
                "The end element (" + end.text() + ") is not in the paragraph");
        if (fromIndex > toIndex) throw new OfficeStamperException(
                "The start element (" + start.text() + ") is after the end element ("
                + end.text() + ")");
        // The commented text spans the top-level elements from the start anchor to the end
        // anchor (the anchors themselves carry no text); find it in the canonical text and
        // splice it out with the insert.
        var prefix = new StringBuilder();
        for (var i = 0; i < fromIndex; i++) prefix.append(XmlElement.textOf(content.get(i)));
        var expression = new StringBuilder();
        for (var i = fromIndex; i <= toIndex; i++) expression.append(XmlElement.textOf(content.get(i)));
        var text = asString();
        var from = text.indexOf(expression.toString(), prefix.length());
        if (from < 0) throw new OfficeStamperException(
                "The commented text is not present in the paragraph's canonical text");
        XmlSplicer.replaceSpan(p, from, from + expression.length(), insert);
    }

    /// Index of the given raw node among the paragraph's top-level element children, or of the
    /// top-level element whose subtree contains it.
    ///
    /// @param content the paragraph's top-level element children
    /// @param raw the node to locate
    /// @return the index of the element containing the node, or `-1` when none does
    private static int indexContaining(List<org.w3c.dom.Element> content, org.w3c.dom.Node raw) {
        for (var i = 0; i < content.size(); i++) {
            if (content.get(i) == raw) return i;
            if (Ooxml.descendants(content.get(i), raw.getLocalName())
                     .stream()
                     .anyMatch(e -> e == raw)) return i;
        }
        return -1;
    }

    @Override
    public String asString() {
        return XmlElement.textOf(p);
    }

    @Override
    public Content content() {
        return new XmlElement(p, part).content();
    }

    @Override
    public void apply(Consumer<Element> consumer) {
        for (var element : new XmlElement(p, part).content()
                                                  .elements()) {
            consumer.accept(element);
        }
    }

    @Override
    public Collection<Comment> getComments() {
        var out = new java.util.ArrayList<Comment>();
        for (var start : Ooxml.descendants(p, "commentRangeStart")) {
            var comment = XmlHooks.resolve(part, start);
            if (comment != null) out.add(comment);
        }
        return out;
    }

    @Override
    public Optional<Table.Row> parentTableRow() {
        return Optional.empty();
    }

    @Override
    public Optional<Table> parentTable() {
        return Optional.empty();
    }

    @Override
    public String toString() {
        return asString();
    }
}
