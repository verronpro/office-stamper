package pro.verron.officestamper.utils.openpackaging;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.openpackaging.OpenpackagingUtils]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.openpackaging.OpenpackagingUtils] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class OpenpackagingUtils extends pro.verron.officestamper.docx.openpackaging.OpenpackagingUtils {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public OpenpackagingUtils() {
        // Empty on purpose: no state to initialize.
    }
}
