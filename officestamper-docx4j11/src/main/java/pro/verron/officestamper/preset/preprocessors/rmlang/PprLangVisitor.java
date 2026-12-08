package pro.verron.officestamper.preset.preprocessors.rmlang;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.preset.rmlang.PprLangVisitor]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.preset.rmlang.PprLangVisitor] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class PprLangVisitor extends pro.verron.officestamper.docx.preset.rmlang.PprLangVisitor {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public PprLangVisitor() {
        // Empty on purpose: no state to initialize.
    }
}
