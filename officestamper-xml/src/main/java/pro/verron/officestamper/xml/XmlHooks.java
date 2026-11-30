package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.AnchoredComment;
import pro.verron.officestamper.api.Element;
import pro.verron.officestamper.api.Hooks;
import pro.verron.officestamper.api.OfficePart;
import pro.verron.officestamper.api.Tag;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import org.jspecify.annotations.Nullable;

/// Raw-XML implementation of [Hooks]: scans a part or element subtree for `officestamper` hook
/// smart tags, and resolves the anchored comments of a part.
final class XmlHooks implements Hooks {

    private static final String TAG_ELEMENT = "officestamper";

    @Override
    public Iterator<Tag> ofHooks(OfficePart part) {
        if (!(part instanceof XmlPart xmlPart)) throw new IllegalArgumentException(
                "OfficePart is not a raw-XML part: " + part.getClass()
                                                           .getName());
        return scan(xmlPart.contentRoot(), xmlPart);
    }

    @Override
    public Iterator<Tag> ofHooks(Element scope) {
        var node = XmlElement.rawOf(scope);
        var part = ((XmlElement) scope).owner();
        return scan(node, part);
    }

    @Override
    public Iterator<AnchoredComment> ofComments(OfficePart part) {
        if (!(part instanceof XmlPart xmlPart)) throw new IllegalArgumentException(
                "OfficePart is not a raw-XML part: " + part.getClass()
                                                           .getName());
        var result = new ArrayList<AnchoredComment>();
        for (var start : Ooxml.descendants(xmlPart.contentRoot(), "commentRangeStart")) {
            var comment = resolve(xmlPart, start);
            if (comment != null) result.add(comment);
        }
        return result.iterator();
    }

    /// Resolves a `w:commentRangeStart` into a fully-anchored comment, or `null` when the range
    /// end, the reference or the comment object cannot resolve.
    static @Nullable XmlAnchoredComment resolve(XmlPart part, org.w3c.dom.Element start) {
        var id = Ooxml.attrOrNull(start, "id");
        if (id == null) return null;
        var end = findAfter(part.contentRoot(), start, "commentRangeEnd", id);
        if (end == null) return null;
        var reference = findAfter(part.contentRoot(), start, "commentReference", id);
        var commentElement = commentById(part, id);
        if (commentElement == null) return null;
        return new XmlAnchoredComment(part, commentElement, start, end, reference);
    }

    /// Returns the `w:comment` element with the given id from the comments part, or `null`.
    private static org.w3c.dom.@Nullable Element commentById(XmlPart part, String id) {
        if (!(part.document() instanceof XmlDocument xmlDocument)) return null;
        var commentsDom = xmlDocument.commentsDom();
        if (commentsDom == null) return null;
        for (var comment : Ooxml.descendants(commentsDom.getDocumentElement(), "comment")) {
            if (id.equals(Ooxml.attrOrNull(comment, "id"))) return comment;
        }
        return null;
    }

    /// Returns the first element with the given local name and `w:id`, in document order
    /// strictly after the given node within the root's subtree, or `null`.
    private static org.w3c.dom.@Nullable Element findAfter(
            org.w3c.dom.Node root,
            org.w3c.dom.Node after,
            String local,
            String id
    ) {
        var passed = new boolean[] {false};
        var result = new java.util.concurrent.atomic.AtomicReference<org.w3c.dom.@Nullable Element>();
        walk(root, node -> {
            if (node == after) passed[0] = true;
            else if (passed[0] && result.get() == null
                     && Ooxml.isW(node, local)
                     && id.equals(Ooxml.attrOrNull(node, "id"))) {
                result.set((org.w3c.dom.Element) node);
            }
        });
        return result.get();
    }

    private static void walk(org.w3c.dom.Node node, java.util.function.Consumer<org.w3c.dom.Node> consumer) {
        consumer.accept(node);
        for (var child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            walk(child, consumer);
        }
    }

    private static Iterator<Tag> scan(org.w3c.dom.Node root, XmlPart part) {
        var out = new ArrayList<Tag>();
        for (var tag : Ooxml.descendants(root, "smartTag")) {
            if (TAG_ELEMENT.equals(Ooxml.attrOrNull(tag, "element"))) out.add(new XmlTag(tag, part));
        }
        return Collections.unmodifiableList(out)
                          .iterator();
    }
}
