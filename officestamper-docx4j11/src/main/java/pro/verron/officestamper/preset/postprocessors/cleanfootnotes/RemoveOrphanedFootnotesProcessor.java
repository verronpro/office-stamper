package pro.verron.officestamper.preset.postprocessors.cleanfootnotes;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.preset.cleanfootnotes.RemoveOrphanedFootnotesProcessor]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.preset.cleanfootnotes.RemoveOrphanedFootnotesProcessor] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class RemoveOrphanedFootnotesProcessor extends pro.verron.officestamper.docx.preset.cleanfootnotes.RemoveOrphanedFootnotesProcessor {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public RemoveOrphanedFootnotesProcessor() {
        // Empty on purpose: no state to initialize.
    }
}
