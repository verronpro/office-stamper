package pro.verron.officestamper.preset.postprocessors.cleanendnotes;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.preset.cleanendnotes.RemoveOrphanedEndnotesProcessor]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.preset.cleanendnotes.RemoveOrphanedEndnotesProcessor] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class RemoveOrphanedEndnotesProcessor extends pro.verron.officestamper.docx.preset.cleanendnotes.RemoveOrphanedEndnotesProcessor {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public RemoveOrphanedEndnotesProcessor() {
        // Empty on purpose: no state to initialize.
    }
}
