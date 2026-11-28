package pro.verron.officestamper.utils.pml;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.pml.PptxRenderer]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.pml.PptxRenderer] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class PptxRenderer extends pro.verron.officestamper.docx.pml.PptxRenderer {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public PptxRenderer() {
        // Empty on purpose: no state to initialize.
    }
}
