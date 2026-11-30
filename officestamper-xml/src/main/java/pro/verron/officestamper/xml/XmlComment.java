package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.Comment;

/// Raw-XML implementation of [Comment]: a `w:comment` element of the comments part.
final class XmlComment implements Comment {

    private final org.w3c.dom.Element comment;

    XmlComment(org.w3c.dom.Element comment) {
        this.comment = comment;
    }

    @Override
    public String id() {
        return Ooxml.attr(comment, "id");
    }

    @Override
    public String author() {
        // The w:author attribute is technically optional in OOXML; the api contract is non-null.
        var author = Ooxml.attrOrNull(comment, "author");
        return author == null ? "" : author;
    }

    @Override
    public String text() {
        return XmlElement.textOf(comment);
    }
}
