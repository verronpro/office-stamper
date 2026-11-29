package pro.verron.officestamper.xml.preset;

import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.PostProcessor;
import pro.verron.officestamper.xml.Ooxml;
import pro.verron.officestamper.xml.XmlDocument;

import java.util.List;

/// The makeshift raw-XML counterpart of the docx provider's comment remover: strips every
/// comment range marker from the main document part and clears the comments part, so the
/// stamped document carries no comment machinery.
public final class XmlCommentRemover
        implements PostProcessor {

    /// Creates a comment remover post-processor.
    public XmlCommentRemover() {
        // Empty on purpose: no state to initialize.
    }

    @Override
    public void process(OfficeDocument document) {
        var doc = document.unwrap(XmlDocument.class);
        for (var local : List.of("commentRangeStart", "commentRangeEnd", "commentReference")) {
            // Snapshot first: removing from the live tree invalidates the walk.
            var markers = List.copyOf(Ooxml.descendants(doc.documentDom()
                                                           .getDocumentElement(), local));
            for (var marker : markers) {
                var parent = marker.getParentNode();
                if (parent != null) parent.removeChild(marker);
            }
        }
        var commentsDom = doc.commentsDom();
        if (commentsDom == null) return;
        var comments = Ooxml.descendants(commentsDom.getDocumentElement(), "comment");
        for (var comment : comments) {
            var parent = comment.getParentNode();
            if (parent != null) parent.removeChild(comment);
        }
    }
}
