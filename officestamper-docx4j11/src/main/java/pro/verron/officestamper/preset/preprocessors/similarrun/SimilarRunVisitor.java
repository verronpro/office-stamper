package pro.verron.officestamper.preset.preprocessors.similarrun;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.preset.similarrun.SimilarRunVisitor]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.preset.similarrun.SimilarRunVisitor] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class SimilarRunVisitor extends pro.verron.officestamper.docx.preset.similarrun.SimilarRunVisitor {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public SimilarRunVisitor() {
        // Empty on purpose: no state to initialize.
    }
}
