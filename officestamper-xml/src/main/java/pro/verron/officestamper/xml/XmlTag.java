package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.AnchoredComment;
import pro.verron.officestamper.api.Insert;
import pro.verron.officestamper.api.Paragraph;
import pro.verron.officestamper.api.Tag;

import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/// Raw-XML implementation of [Tag]: an `officestamper` hook smart tag of the part's DOM.
final class XmlTag extends XmlElement implements Tag {

    XmlTag(org.w3c.dom.Node node, XmlPart part) {
        super(node, part);
    }

    private org.w3c.dom.Element tag() {
        return (org.w3c.dom.Element) node();
    }

    @Override
    public Paragraph paragraph() {
        return XmlParagraph.enclosing(owner(), node());
    }

    @Override
    public String expression() {
        return text();
    }

    @Override
    public Optional<AnchoredComment> embeddedComment() {
        for (var start : Ooxml.descendants(node(), "commentRangeStart")) {
            var resolved = XmlHooks.resolve(owner(), start);
            if (resolved != null) return Optional.of(resolved);
        }
        return Optional.empty();
    }

    @Override
    public AnchoredComment skeletonComment() {
        return XmlAnchoredComment.skeleton(owner(), this);
    }

    @Override
    public @Nullable String type() {
        return attribute("type");
    }

    @Override
    public @Nullable String attribute(String name) {
        for (var pr : Ooxml.elementChildren(node())) {
            if (!Ooxml.isW(pr, "smartTagPr")) continue;
            for (var attr : Ooxml.elementChildren(pr)) {
                if (Ooxml.isW(attr, "attr")
                    && Objects.equals(name, Ooxml.attrOrNull(attr, "name"))) {
                    return Ooxml.attrOrNull(attr, "val");
                }
            }
        }
        return null;
    }

    @Override
    public void setAttribute(String name, String value) {
        var dom = node().getOwnerDocument();
        for (var pr : Ooxml.elementChildren(node())) {
            if (!Ooxml.isW(pr, "smartTagPr")) continue;
            for (var attr : Ooxml.elementChildren(pr)) {
                if (Ooxml.isW(attr, "attr")
                    && Objects.equals(name, Ooxml.attrOrNull(attr, "name"))) {
                    attr.setAttributeNS(Ooxml.W, "w:val", value);
                    return;
                }
            }
        }
        var pr = dom.createElementNS(Ooxml.W, "w:smartTagPr");
        var attr = dom.createElementNS(Ooxml.W, "w:attr");
        attr.setAttributeNS(Ooxml.W, "w:name", name);
        attr.setAttributeNS(Ooxml.W, "w:val", value);
        pr.appendChild(attr);
        var firstChild = node().getFirstChild();
        if (firstChild != null) node().insertBefore(pr, firstChild);
        else node().appendChild(pr);
    }

    @Override
    public void replace(Insert insert) {
        var dom = node().getOwnerDocument();
        var effective = insert.runProperties() != null
                ? insert.runProperties()
                : runProperties();
        // The smartTagPr is the tag's own machinery (attributes), not its content: it survives
        // the replacement, like docx4j's CTSmartTagRun.getSmartTagPr() living outside the
        // content list.
        var children = Ooxml.elementChildren(node())
                            .stream()
                            .filter(child -> !Ooxml.isW(child, "smartTagPr"))
                            .toList();
        for (var child : children) node().removeChild(child);
        for (var element : insert.elements()) {
            var raw = Ooxml.adopt(dom, XmlElement.rawOf(element));
            if (Ooxml.isW(raw, "r") && effective instanceof XmlRunProperties(var rPr)) {
                Ooxml.applyRunProperties(dom, (org.w3c.dom.Element) raw, rPr);
            }
            node().appendChild(raw);
        }
    }

    @Override
    public void remove() {
        var parent = node().getParentNode();
        if (parent == null) throw new IllegalStateException("Cannot remove a detached tag");
        parent.removeChild(node());
    }

    @Override
    public void inline() {
        var parent = node().getParentNode();
        // The tag may have been inlined by a previous pass when the same part was visited more
        // than once (e.g. a header shared by several sections).
        if (parent == null) return;
        // The smartTagPr is tag machinery, not content: it is dropped with the tag.
        var children = Ooxml.elementChildren(node())
                            .stream()
                            .filter(child -> !Ooxml.isW(child, "smartTagPr"))
                            .toList();
        for (var child : children) parent.insertBefore(child, node());
        parent.removeChild(node());
    }
}
