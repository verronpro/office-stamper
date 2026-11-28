package pro.verron.officestamper.api;

import java.util.Iterator;

/// Discovers hook [Tag]s within a document part or any element subtree.
///
/// The concrete, library-specific discovery (recursing through paragraphs, tables, SDTs,
/// textboxes and drawings) is supplied by a provider and consumed by the engine's hook orchestration.
///
/// Subtree-scoped discovery exists because deep-copied subtrees (e.g. a table row duplicated by a
/// repeat processor) must have their hook tags re-discovered before being rebound to a new context.
public interface Hooks {

    /// Returns an iterator over the hook tags found in the given part.
    ///
    /// @param part the part to scan for hook tags
    /// @return an iterator over the hook tags found in the part
    Iterator<Tag> ofHooks(OfficePart part);

    /// Returns an iterator over the hook tags found within the given element's subtree.
    ///
    /// @param scope the element whose subtree to scan for hook tags
    /// @return an iterator over the hook tags found within the given subtree
    Iterator<Tag> ofHooks(Element scope);

    /// Discovers the anchored comments of a part: every comment whose range (start, end and
    /// reference markers) fully resolves within the part content.
    ///
    /// @param part the part to scan for anchored comments
    /// @return an iterator over the resolved anchored comments
    Iterator<AnchoredComment> ofComments(OfficePart part);
}
