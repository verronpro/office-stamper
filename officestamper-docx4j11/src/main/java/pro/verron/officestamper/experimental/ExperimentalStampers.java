package pro.verron.officestamper.experimental;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.experimental.ExperimentalStampers]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.experimental.ExperimentalStampers] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class ExperimentalStampers extends pro.verron.officestamper.docx.experimental.ExperimentalStampers {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public ExperimentalStampers() {
        // Empty on purpose: no state to initialize.
    }
}
