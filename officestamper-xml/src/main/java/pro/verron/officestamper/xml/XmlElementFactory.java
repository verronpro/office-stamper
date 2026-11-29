package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.Element;
import pro.verron.officestamper.api.ElementFactory;
import pro.verron.officestamper.api.RunProperties;

import java.util.List;
import org.jspecify.annotations.Nullable;

/// Raw-XML implementation of [ElementFactory]: creates `w:r`/`w:p` elements in the part's DOM.
final class XmlElementFactory implements ElementFactory {

    private final XmlPart owner;

    XmlElementFactory(XmlPart owner) {
        this.owner = owner;
    }

    private org.w3c.dom.Document dom() {
        return owner.contentRoot()
                    .getOwnerDocument();
    }

    @Override
    public Element run(String text) {
        return new XmlElement(Ooxml.newRun(dom(), text), owner);
    }

    @Override
    public Element run(String text, @Nullable RunProperties properties) {
        var run = Ooxml.newRun(dom(), text);
        if (properties != null) apply(run, properties);
        return new XmlElement(run, owner);
    }

    @Override
    public Element lineBreak(String text) {
        var dom = dom();
        var run = dom.createElementNS(Ooxml.W, "w:r");
        run.appendChild(Ooxml.newText(dom, text));
        run.appendChild(Ooxml.newBr(dom));
        return new XmlElement(run, owner);
    }

    @Override
    public Element paragraph(String text) {
        return new XmlElement(Ooxml.newParagraph(dom(), text), owner);
    }

    @Override
    public Element paragraph(List<Element> content) {
        var dom = dom();
        var p = dom.createElementNS(Ooxml.W, "w:p");
        for (var element : content) p.appendChild(Ooxml.adopt(dom, XmlElement.rawOf(element)));
        return new XmlElement(p, owner);
    }

    private static void apply(org.w3c.dom.Element run, RunProperties properties) {
        if (properties instanceof XmlRunProperties(var rPr)) {
            Ooxml.applyRunProperties(run.getOwnerDocument(), run, rPr);
            return;
        }
        throw new IllegalArgumentException(
                "Unsupported RunProperties implementation: " + properties.getClass()
                                                                          .getName());
    }
}
