package pro.verron.officestamper.api;

/// Post-processor that removes smart tags of a given element name while preserving their content.
///
/// The concrete, library-specific traversal is supplied by a provider (R2-3).
public abstract class HookRemover
        implements PostProcessor {

    private final String element;

    /// Constructs a remover targeting the given smart-tag element name.
    ///
    /// @param element the name of the smart-tag element to remove
    protected HookRemover(String element) {
        this.element = element;
    }

    /// Returns the name of the smart-tag element this remover targets.
    ///
    /// @return the name of the smart-tag element this remover targets
    public String element() {
        return element;
    }
}
