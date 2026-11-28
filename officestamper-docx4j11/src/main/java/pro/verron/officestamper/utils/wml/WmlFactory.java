package pro.verron.officestamper.utils.wml;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.wml.WmlFactory]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.wml.WmlFactory] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class WmlFactory extends pro.verron.officestamper.docx.wml.WmlFactory {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public WmlFactory() {
        // Empty on purpose: no state to initialize.
    }
}
