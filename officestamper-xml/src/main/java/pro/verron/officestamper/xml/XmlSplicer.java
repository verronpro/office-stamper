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
    ///
    /// @param node the DOM node backing the unit
    /// @param start the unit's inclusive start offset in the canonical text
    /// @param end the unit's exclusive end offset in the canonical text
    /// @param text the canonical text the unit contributes
    /// @param splittable whether the unit's boundaries can be split around a text offset
    private record Unit(org.w3c.dom.Node node, int start, int end, String text, boolean splittable) {}

    /// Replaces the span `[from, to)` of the paragraph's canonical text with the insert's
    /// elements. The insert's explicit run properties are applied to the inserted runs; when it
    /// carries none, the properties of the first affected run are cloned onto them, preserving
    /// the replaced text's formatting.
    ///
    /// @param paragraph the paragraph whose canonical text is spliced
    /// @param from the inclusive start offset of the span, in canonical text coordinates
    /// @param to the exclusive end offset of the span, in canonical text coordinates
    /// @param insert the replacement content, carrying optional explicit run properties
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
    ///
    /// @param paragraph the paragraph whose canonical text is spliced
    /// @param from the inclusive start offset of the span, in canonical text coordinates
    /// @param to the exclusive end offset of the span, in canonical text coordinates
    /// @param newNodes the replacement nodes to insert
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
        var first = firstOverlap(units, from, to);
        if (first == null) throw new OfficeStamperException(
                "The span to replace is not backed by any run of the paragraph");
        var insertionParent = first.node()
                                    .getParentNode();
        if (insertionParent == null) throw new OfficeStamperException(
                "The run carrying the span is not attached to the document");
        var last = lastOverlap(units, from, to);
        if (last == null) throw new OfficeStamperException(
                "The span to replace is not backed by any run of the paragraph");

        // Units kept with trimmed text: the first carries the text before the span, the last the
        // text after it (the last of a single-unit span is split via a fresh suffix run).
        var keepFirst = from > first.start();
        var keepLast = last != first && to < last.end();
        var suffix = trim(dom, first, last, from, to, keepFirst, keepLast);
        removeCovered(units, from, to, first, keepFirst, last, keepLast);
        var effective = explicitRPr != null
                ? explicitRPr
                : Ooxml.findRPr((org.w3c.dom.Element) first.node());
        insert(dom, insertionParent, last, keepLast, newNodes, effective, suffix);
    }

    /// Returns the first unit overlapping the span `[from, to)`, or `null` when none does.
    ///
    /// @param units the paragraph's units, in document order
    /// @param from the inclusive start offset of the span
    /// @param to the exclusive end offset of the span
    /// @return the first overlapping unit, or `null` when none overlaps
    private static @Nullable Unit firstOverlap(List<Unit> units, int from, int to) {
        for (var unit : units) {
            if (unit.end() > from && unit.start() < to) return unit;
        }
        return null;
    }

    /// Returns the last unit overlapping the span `[from, to)`, or `null` when none does.
    ///
    /// @param units the paragraph's units, in document order
    /// @param from the inclusive start offset of the span
    /// @param to the exclusive end offset of the span
    /// @return the last overlapping unit, or `null` when none overlaps
    private static @Nullable Unit lastOverlap(List<Unit> units, int from, int to) {
        Unit last = null;
        for (var unit : units) {
            if (unit.end() > from && unit.start() < to) last = unit;
        }
        return last;
    }

    /// Trims the first/last overlapping units around the span boundaries and returns the text
    /// carved out after the span (empty when the span ends at its last unit's end).
    ///
    /// @param dom the document owning the units
    /// @param first the first overlapping unit, trimmed to its prefix when kept
    /// @param last the last overlapping unit, trimmed to its suffix when kept
    /// @param from the inclusive start offset of the span
    /// @param to the exclusive end offset of the span
    /// @param keepFirst whether the first unit is kept with its prefix text
    /// @param keepLast whether the last unit is kept with its suffix text
    /// @return the text carved out after the span, or an empty string when none
    private static String trim(
            org.w3c.dom.Document dom,
            Unit first,
            Unit last,
            int from,
            int to,
            boolean keepFirst,
            boolean keepLast
    ) {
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
        return suffix;
    }

    /// Removes every overlapping unit that is not kept (trimmed first/last).
    ///
    /// @param units the paragraph's units, in document order
    /// @param from the inclusive start offset of the span
    /// @param to the exclusive end offset of the span
    /// @param first the first overlapping unit
    /// @param keepFirst whether the first unit is kept
    /// @param last the last overlapping unit
    /// @param keepLast whether the last unit is kept
    private static void removeCovered(
            List<Unit> units,
            int from,
            int to,
            Unit first,
            boolean keepFirst,
            Unit last,
            boolean keepLast
    ) {
        for (var unit : units) {
            var overlapping = unit.end() > from && unit.start() < to;
            var kept = (unit == first && keepFirst) || (unit == last && keepLast);
            if (overlapping && !kept) {
                unit.node()
                    .getParentNode()
                    .removeChild(unit.node());
            }
        }
    }

    /// Inserts the replacement nodes (and a fresh suffix run when one was carved out of the
    /// first unit) right before the first node that stays after the span. Runs carrying no
    /// `w:rPr` receive a clone of the effective run properties.
    ///
    /// @param dom the document owning the inserted nodes
    /// @param insertionParent the parent node the replacements are inserted into
    /// @param last the last overlapping unit, whose node anchors the insertion point
    /// @param keepLast whether the last unit is kept (it anchors the insertion point itself)
    /// @param newNodes the replacement nodes to insert
    /// @param effective the run properties cloned onto the inserted runs, or `null` when none
    /// @param suffix the fresh suffix run's text, or an empty string when none
    private static void insert(
            org.w3c.dom.Document dom,
            org.w3c.dom.Node insertionParent,
            Unit last,
            boolean keepLast,
            List<org.w3c.dom.Node> newNodes,
            org.w3c.dom.@Nullable Element effective,
            String suffix
    ) {
        var before = keepLast ? last.node() : last.node()
                                                  .getNextSibling();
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
