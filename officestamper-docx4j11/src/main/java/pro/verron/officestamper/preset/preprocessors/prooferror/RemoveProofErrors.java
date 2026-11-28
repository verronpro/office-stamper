package pro.verron.officestamper.preset.preprocessors.prooferror;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.preset.prooferror.RemoveProofErrors]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.preset.prooferror.RemoveProofErrors] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class RemoveProofErrors extends pro.verron.officestamper.docx.preset.prooferror.RemoveProofErrors {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public RemoveProofErrors() {
        // Empty on purpose: no state to initialize.
    }
}
