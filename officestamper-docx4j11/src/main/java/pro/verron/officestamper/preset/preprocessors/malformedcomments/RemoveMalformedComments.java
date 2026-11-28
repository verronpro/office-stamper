package pro.verron.officestamper.preset.preprocessors.malformedcomments;

/// Deprecated compatibility shim: this type moved to [pro.verron.officestamper.docx.preset.malformedcomments.RemoveMalformedComments]
/// in the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.preset.malformedcomments.RemoveMalformedComments] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class RemoveMalformedComments extends pro.verron.officestamper.docx.preset.malformedcomments.RemoveMalformedComments {

    /// Binary-compatibility shim constructor, delegating to the superclass constructor.
    public RemoveMalformedComments() {
        // Empty on purpose: no state to initialize.
    }
}
