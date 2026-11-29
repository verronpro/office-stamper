package pro.verron.officestamper.xml.preset;

import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.PreProcessor;
import pro.verron.officestamper.xml.Ooxml;
import pro.verron.officestamper.xml.XmlDocument;

import java.util.List;

/// The makeshift raw-XML counterpart of the docx provider's comment hooker: wraps every
/// `w:commentRangeStart` of the main document part into a `processor`-typed hook smart tag, so
/// the engine can dispatch comment processors through the tag's embedded comment.
public final class XmlCommentHooker
        implements PreProcessor {

    /// Creates a comment hooker pre-processor.
    public XmlCommentHooker() {
        // Empty on purpose: no state to initialize.
    }

    @Override
    public void process(OfficeDocument document) {
        var doc = document.unwrap(XmlDocument.class);
        // Snapshot first: the mutation re-parents the range start into the smart tag.
        var starts = List.copyOf(
                Ooxml.descendants(doc.documentDom()
                                     .getDocumentElement(), "commentRangeStart"));
        for (var start : starts) hook(doc.documentDom(), start);
    }

    private static void hook(org.w3c.dom.Document dom, org.w3c.dom.Element start) {
        var parent = start.getParentNode();
        if (parent == null) return;
        var tag = Ooxml.newSmartTag(dom, "processor", "");
        parent.replaceChild(tag, start);
        // The tag's content is the comment range itself, not an expression run: drop the empty
        // expression run the helper pre-created.
        var runs = Ooxml.elementChildren(tag)
                        .stream()
                        .filter(e -> Ooxml.isW(e, "r"))
                        .toList();
        for (var run : runs) tag.removeChild(run);
        tag.appendChild(start);
    }
}
