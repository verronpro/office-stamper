package pro.verron.officestamper.xml.preset;

import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.PostProcessor;
import pro.verron.officestamper.xml.Ooxml;
import pro.verron.officestamper.xml.XmlDocument;

import java.util.Collections;
import java.util.IdentityHashMap;

/// The makeshift raw-XML counterpart of the docx provider's hook remover: unwraps every
/// `officestamper` hook smart tag, replacing it with its own content in its parent, so the
/// stamped document carries no engine machinery.
public final class XmlHookRemover
        implements PostProcessor {

    private final String element;

    /// Constructs a new [XmlHookRemover] with the specified smart tag element name.
    ///
    /// @param element the value of the `w:element` attribute of the smart tags to remove
    public XmlHookRemover(String element) {
        this.element = element;
    }

    @Override
    public void process(OfficeDocument document) {
        var doc = document.unwrap(XmlDocument.class);
        var seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var tag : Ooxml.descendants(doc.documentDom()
                                            .getDocumentElement(), "smartTag")) {
            var parent = tag.getParentNode();
            // The tag may have been unwrapped by a previous pass when the same part was visited
            // more than once (e.g. a header shared by several sections) — hence the null parent.
            var matched = element.equals(Ooxml.attrOrNull(tag, "element"))
                          && seen.add(tag)
                          && parent != null;
            if (!matched) continue;
            // The smartTagPr is tag machinery, not content: it is dropped with the tag.
            var children = Ooxml.elementChildren(tag)
                                .stream()
                                .filter(child -> !Ooxml.isW(child, Ooxml.SMART_TAG_PR))
                                .toList();
            for (var child : children) {
                parent.insertBefore(child, tag);
            }
            parent.removeChild(tag);
        }
    }
}
