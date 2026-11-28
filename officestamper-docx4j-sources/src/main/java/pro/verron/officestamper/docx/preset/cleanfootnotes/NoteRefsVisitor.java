package pro.verron.officestamper.docx.preset.cleanfootnotes;

import org.docx4j.utils.TraversalUtilVisitor;
import org.docx4j.wml.CTFtnEdnRef;

import java.math.BigInteger;
import java.util.SortedSet;
import java.util.TreeSet;

/// Collects the ids of footnote references encountered during document traversal.
public class NoteRefsVisitor
        extends TraversalUtilVisitor<CTFtnEdnRef> {

    /// Creates an empty visitor.
    public NoteRefsVisitor() {
        // Empty on purpose: no state to initialize.
    }

    private final SortedSet<BigInteger> ids = new TreeSet<>();

    @Override
    public void apply(CTFtnEdnRef element) {
        ids.add(element.getId());
    }

    /// Returns the ids of the footnote references collected so far.
    ///
    /// @return the sorted set of referenced footnote ids
    public SortedSet<BigInteger> referencedNoteIds() {
        return ids;
    }
}
