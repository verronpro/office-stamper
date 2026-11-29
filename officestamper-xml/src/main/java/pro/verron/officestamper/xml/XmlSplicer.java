package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.Insert;
import pro.verron.officestamper.api.OfficeStamperException;
import pro.verron.officestamper.api.RunProperties;

import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/// Splices a character span out of a paragraph's canonical text, replacing it with given nodes.
/// The machinery shared by [XmlParagraph#replace(String, Insert)] and the makeshift
/// placeholder hooker: placeholder offsets are computed against the canonical text (the same
/// rendering as [XmlElement#text()]), so the splice walks the paragraph's runs in document
/// order, splitting the first and last affected runs around the span boundaries.
public final class XmlSplicer {

    private XmlSplicer() {
        throw new OfficeStamperException("Utility class should not be instantiated");
    }

    /// A unit of canonical text backed by a single node (a run contributing its `w:t`/`w:tab`/
    /// `w:br` content, or a bare `w:tab`/`w:br`).
    private record Unit(org.w3c.dom.Node node, int start, int end, String text, boolean splittable) {}

    /// Replaces the span `[from, to)` of the paragraph's canonical text with the insert's
    /// elements. The insert's explicit run properties are applied to the inserted runs; when it
    /// carries none, the properties of the first affected run are cloned onto them, preserving
    /// the replaced text's formatting.
    static void replaceSpan(
            org.w3c.dom.Element paragraph,
            int from,
            int to,
            Insert insert
    ) {
        var explicit = explicitRPr(insert.runProperties());
        core(paragraph, from, to, nodesOf(insert.elements()), explicit);
    }

    /// Runs the same splice with pre-built replacement nodes (e.g. a hook smart tag); the
    /// formatting of the first affected run is cloned onto the inserted runs.
    public static void replaceSpan(
            org.w3c.dom.Element paragraph,
            int from,
            int to,
            List<org.w3c.dom.Node> newNodes
    ) {
        core(paragraph, from, to, newNodes, null);
    }

    private static org.w3c.dom.@Nullable Element explicitRPr(@Nullable RunProperties properties) {
        if (properties == null) return null;
        if (properties instanceof XmlRunProperties(var rPr)) return rPr;
        throw new IllegalArgumentException(
                "Unsupported RunProperties implementation: " + properties.getClass()
                                                                          .getName());
    }

    private static List<org.w3c.dom.Node> nodesOf(List<pro.verron.officestamper.api.Element> elements) {
        return elements.stream()
                       .map(XmlElement::rawOf)
                       .toList();
    }

    private static void core(
            org.w3c.dom.Element paragraph,
            int from,
            int to,
            List<org.w3c.dom.Node> newNodes,
            org.w3c.dom.@Nullable Element explicitRPr
    ) {
        var dom = paragraph.getOwnerDocument();
        var units = collectUnits(paragraph);
        Unit first = null;
        Unit last = null;
        for (var unit : units) {
            if (unit.end() > from && unit.start() < to) {
                if (first == null) first = unit;
                last = unit;
            }
        }
        if (first == null) throw new OfficeStamperException(
                "The span to replace is not backed by any run of the paragraph");
        var insertionParent = first.node()
                                    .getParentNode();
        if (insertionParent == null) throw new OfficeStamperException(
                "The run carrying the span is not attached to the document");

        // Units kept with trimmed text: the first carries the text before the span, the last the
        // text after it (the last of a single-unit span is split via a fresh suffix run).
        var keepFirst = from > first.start();
        var keepLast = last != first && to < last.end();
        var suffix = "";
        if (keepFirst) {
            requireSplittable(first);
            Ooxml.setRunText(dom, (org.w3c.dom.Element) first.node(),
                    first.text()
                         .substring(0, from - first.start()));
        }
        if (keepLast) {
            requireSplittable(last);
            suffix = last.text()
                         .substring(to - last.start());
            Ooxml.setRunText(dom, (org.w3c.dom.Element) last.node(), suffix);
        }
        else if (last == first && to < first.end()) {
            requireSplittable(first);
            suffix = first.text()
                          .substring(to - first.start());
        }

        // Every overlapping unit that is not kept (trimmed first/last) is removed.
        for (var unit : units) {
            if (!(unit.end() > from && unit.start() < to)) continue;
            if (unit == first && keepFirst) continue;
            if (unit == last && keepLast) continue;
            unit.node()
                .getParentNode()
                .removeChild(unit.node());
        }

        // Insert the replacement nodes (and a fresh suffix run when one was carved out of the
        // first unit) right before the first node that stays after the span.
        var before = keepLast ? last.node() : last.node()
                                                  .getNextSibling();
        var effective = explicitRPr != null
                ? explicitRPr
                : Ooxml.findRPr((org.w3c.dom.Element) first.node());
        for (var raw : newNodes) {
            var node = Ooxml.adopt(dom, raw);
            applyRunProperties(dom, node, effective);
            insertionParent.insertBefore(node, before);
        }
        if (!suffix.isEmpty()) {
            var run = Ooxml.newRun(dom, suffix);
            applyRunProperties(dom, run, effective);
            insertionParent.insertBefore(run, before);
        }
    }

    private static void requireSplittable(Unit unit) {
        if (!unit.splittable()) throw new OfficeStamperException(
                "A splice boundary falls inside a non-splittable run (w:tab/w:br) of "
                + unit.text());
    }

    private static void applyRunProperties(
            org.w3c.dom.Document dom,
            org.w3c.dom.Node raw,
            org.w3c.dom.@Nullable Element rPr
    ) {
        if (rPr == null) return;
        if (Ooxml.isW(raw, "r")) {
            Ooxml.applyRunProperties(dom, (org.w3c.dom.Element) raw, rPr);
            return;
        }
        for (var run : Ooxml.descendants(raw, "r")) {
            Ooxml.applyRunProperties(dom, run, rPr);
        }
    }

    private static List<Unit> collectUnits(org.w3c.dom.Element paragraph) {
        var units = new ArrayList<Unit>();
        collect(paragraph, units, new int[] {0});
        return units;
    }

    private static void collect(org.w3c.dom.Node node, List<Unit> units, int[] offset) {
        if (Ooxml.isW(node, "r")) {
            var run = (org.w3c.dom.Element) node;
            var text = XmlElement.textOf(node);
            units.add(new Unit(node, offset[0], offset[0] + text.length(), text,
                    Ooxml.isSplittableRun(run)));
            offset[0] += text.length();
            return;
        }
        if (Ooxml.isW(node, "tab") || Ooxml.isW(node, "br") || Ooxml.isW(node, "cr")) {
            var text = Ooxml.isW(node, "tab") ? "\t" : "\n";
            units.add(new Unit(node, offset[0], offset[0] + text.length(), text, false));
            offset[0] += text.length();
            return;
        }
        for (var child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            collect(child, units, offset);
        }
    }
}
