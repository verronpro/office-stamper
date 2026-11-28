package pro.verron.officestamper.preset.processors.repeat;

import pro.verron.officestamper.api.CommentProcessorContext;

/// Deprecated compatibility shim: this type moved to
/// [pro.verron.officestamper.docx.preset.repeat.RepeatParagraphProcessor] in
/// the 4.0 two-module split. Update the import to the new location.
///
/// @deprecated use [pro.verron.officestamper.docx.preset.repeat.RepeatParagraphProcessor] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class RepeatParagraphProcessor
        extends pro.verron.officestamper.docx.preset.repeat.RepeatParagraphProcessor {

    /// Creates a deprecated shim repeat-paragraph processor.
    ///
    /// @param processorContext the processor context to delegate to
    public RepeatParagraphProcessor(CommentProcessorContext processorContext) {
        super(processorContext);
    }
}
