package pro.verron.officestamper.preset.preprocessors.prooferror;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.preset.prooferror.ProofErrVisitor]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.preset.prooferror.ProofErrVisitor] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class ProofErrVisitor extends pro.verron.officestamper.docx.preset.prooferror.ProofErrVisitor {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public ProofErrVisitor() {
        // Empty on purpose: no state to initialize.
    }
}
