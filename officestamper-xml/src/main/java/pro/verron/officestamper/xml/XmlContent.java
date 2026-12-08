package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.Content;
import pro.verron.officestamper.api.Element;

import java.util.ArrayList;
import java.util.List;

/// Raw-XML implementation of [Content]: a live view over the element children of a DOM node.
final class XmlContent implements Content {

    private final org.w3c.dom.Node container;
    private final XmlPart owner;

    XmlContent(org.w3c.dom.Node container, XmlPart owner) {
        this.container = container;
        this.owner = owner;
    }

    @Override
    public List<Element> elements() {
        var out = new ArrayList<Element>();
        for (var child : Ooxml.elementChildren(container)) out.add(new XmlElement(child, owner));
        return List.copyOf(out);
    }

    @Override
    public int indexOf(Element element) {
        var raw = XmlElement.rawOf(element);
        var index = 0;
        for (var child = container.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child == raw) return index;
            if (child.getNodeType() == org.w3c.dom.Node.ELEMENT_NODE) index++;
        }
        return -1;
    }

    @Override
    public void addAll(int index, List<Element> elements) {
        var dom = container.getOwnerDocument();
        var elementChildren = Ooxml.elementChildren(container);
        var reference = index < elementChildren.size() ? elementChildren.get(index) : null;
        for (var element : elements) {
            var raw = Ooxml.adopt(dom, XmlElement.rawOf(element));
            container.insertBefore(raw, reference);
        }
    }

    @Override
    public void remove(Element element) {
        var raw = XmlElement.rawOf(element);
        if (raw.getParentNode() == container) container.removeChild(raw);
    }
}
