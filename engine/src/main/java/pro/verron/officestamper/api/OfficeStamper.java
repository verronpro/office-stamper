package pro.verron.officestamper.api;

import java.util.Set;

/// Contract for stamping a template document with a context and returning the
/// resulting document. The exchanged documents are docx4j-free [OfficeDocument]
/// adapters supplied by a provider module (e.g. docx4j 11 or 17); native access
/// remains available through [OfficeDocument#unwrap(Class)].
///
/// Implementations are discovered through [OfficeStampers]; [#formats()] lets
/// callers ask which template formats a stamper supports before attempting to
/// stamp.
public interface OfficeStamper {

    /// The formats this stamper can stamp, expressed as lowercase file-format
    /// keys (e.g. `"docx"`, `"pptx"`). Implementations should return an
    /// immutable set; the default assumes the historical docx-only behaviour.
    ///
    /// @return the set of supported format keys, never `null` or empty
    default Set<String> formats() {
        return Set.of("docx");
    }

    /// Stamps the given template with the given context and returns the
    /// resulting document. The template is mutated in place and returned.
    ///
    /// @param template the template to stamp
    /// @param context  the context to use for stamping
    /// @return the resulting document after stamping
    OfficeDocument stamp(OfficeDocument template, Object context);
}
