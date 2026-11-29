package pro.verron.officestamper.core;

import pro.verron.officestamper.api.Hook;
import pro.verron.officestamper.api.OfficePart;
import pro.verron.officestamper.api.Tag;

import java.util.ArrayList;
import java.util.List;

/// Interface for hooks that process specific parts of a document.
///
/// Hook resolution: a hook tag carrying `type=processor` wraps a AnchoredComment range and drives a
/// AnchoredComment hook; any other hook tag drives a placeholder (inline) hook. AnchoredComment resolution relies on
/// raw-identity equality between the tag element and the AnchoredComment's start anchor parent (the provider
/// element adapters compare by wrapped native object).
public interface DocxHook
        extends Hook {

    /// Executes the hook's logic within the context of a document processing flow.
    ///
    /// @param engineFactory a factory responsible for creating instances of the [Engine] class, which may be
    ///         used during the execution of the hook's logic
    /// @param contextTree the root of the context tree, representing the hierarchical structure of context
    ///         branches available during document processing
    /// @param evaluationContextFactory a factory for creating evaluation contexts, which are used to
    ///         evaluate expressions and handle dynamic behavior during the document processing flow
    /// @return `true` if the execution of the hook was successful, otherwise `false`
    boolean run(
            EngineFactory engineFactory,
            ContextRoot contextTree,
            OfficeStamperEvaluationContextFactory evaluationContextFactory
    );

    /// Resolves the hooks of the given part into executable hook instances.
    ///
    /// A type=processor tag resolves its anchored comment through its own content
    /// (`Tag#embeddedComment` reads the comment range start embedded in the tag — the legacy
    /// `newCommentHook` path); no identity matching is involved, so the resolution
    /// does not depend on JAXB parent back-pointers.
    ///
    /// @param part the document part to scan
    /// @return the resolved hooks, in document order
    static List<DocxHook> ofHooks(OfficePart part) {
        var discovery = part.hooks();
        var result = new ArrayList<DocxHook>();
        discovery.ofHooks(part).forEachRemaining(tag -> asHook(part, tag, result));
        return result;
    }

    private static void asHook(OfficePart part, Tag tag, List<DocxHook> result) {
        if ("processor".equals(tag.type())) {
            var comment = tag.embeddedComment().orElseGet(tag::skeletonComment);
            result.add(new CommentHook(part, tag, comment));
            return;
        }
        result.add(new TagHook(part, tag));
    }

    /// Returns whether the tag has already been processed by a previous hook pass.
    ///
    /// @param tag the tag to inspect
    /// @return `true` when the tag has already been processed by a previous hook pass
    static boolean executed(Tag tag) {
        return "executed".equals(tag.attribute("status"));
    }

    /// Normalizes the context attribute of the tag: absent or non-numeric values resolve to "0".
    ///
    /// @param tag the tag whose context attribute to normalize
    /// @return the normalized context key
    static String contextKey(Tag tag) {
        var value = tag.attribute("context");
        if (value == null) return "0";
        try {
            return String.valueOf(Integer.parseInt(value));
        } catch (NumberFormatException _) {
            return "0";
        }
    }
}
