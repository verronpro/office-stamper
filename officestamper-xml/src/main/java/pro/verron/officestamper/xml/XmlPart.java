package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.Comment;
import pro.verron.officestamper.api.Content;
import pro.verron.officestamper.api.ElementFactory;
import pro.verron.officestamper.api.Hooks;
import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.OfficePart;

import java.util.ArrayList;
import java.util.List;

/// Raw-XML implementation of [OfficePart]: the `word/document.xml` part of an [XmlDocument].
public final class XmlPart implements OfficePart {

    private final XmlDocument document;
    private final String name;
    private final org.w3c.dom.Element contentRoot;

    XmlPart(XmlDocument document, String name, org.w3c.dom.Element contentRoot) {
        this.document = document;
        this.name = name;
        this.contentRoot = contentRoot;
    }

    /// Returns all `w:p` elements of the given document, in document order.
    ///
    /// @param dom the document whose paragraphs are returned
    /// @return the paragraphs of the document, in document order
    public static List<org.w3c.dom.Element> paragraphs(org.w3c.dom.Document dom) {
        return Ooxml.descendants(dom.getDocumentElement(), "p");
    }

    @Override
    public String name() {
        return name;
    }

    /// Returns the DOM element whose children form this part's content (`w:body`).
    ///
    /// @return the content root element of the part
    org.w3c.dom.Element contentRoot() {
        return contentRoot;
    }

    @Override
    public Content content() {
        return new XmlContent(contentRoot, this);
    }

    @Override
    public List<Comment> comments() {
        var commentsDom = document.commentsDom();
        if (commentsDom == null) return List.of();
        var out = new ArrayList<Comment>();
        for (var comment : Ooxml.descendants(commentsDom.getDocumentElement(), "comment")) {
            out.add(new XmlComment(comment));
        }
        return List.copyOf(out);
    }

    @Override
    public OfficeDocument document() {
        return document;
    }

    @Override
    public Hooks hooks() {
        return new XmlHooks();
    }

    @Override
    public ElementFactory factory() {
        return new XmlElementFactory(this);
    }

    @Override
    public <T> T unwrap(Class<T> type) {
        if (type.isInstance(document)) return type.cast(document);
        throw new IllegalArgumentException(
                "Cannot unwrap the raw-XML OfficePart as " + type.getName());
    }
}
