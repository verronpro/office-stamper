package pro.verron.officestamper.utils.wml;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.wml.WmlUtils]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.wml.WmlUtils] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class WmlUtils extends pro.verron.officestamper.docx.wml.WmlUtils {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public WmlUtils() {
        // Empty on purpose: no state to initialize.
    }
}
