package pro.verron.officestamper.docx.preset.rmlang;

import org.docx4j.utils.TraversalUtilVisitor;
import org.docx4j.wml.P;
import org.docx4j.wml.ParaRPr;

import java.util.ArrayList;
import java.util.List;

/// Collects paragraph run properties carrying a language attribute during document traversal.
public class PprLangVisitor
        extends TraversalUtilVisitor<P> {

    /// Creates an empty visitor.
    public PprLangVisitor() {
        // Empty on purpose: no state to initialize.
    }

    private final List<ParaRPr> paraRPrs = new ArrayList<>();

    @Override
    public void apply(P element, Object parent1, List<Object> siblings) {
        var elementPPr = element.getPPr();
        if (elementPPr == null) return;
        var elementRPr = elementPPr.getRPr();
        if (elementRPr == null) return;
        var elementLang = elementRPr.getLang();
        if (elementLang == null) return;
        paraRPrs.add(elementRPr);
    }

    /// Returns the paragraph run properties collected so far.
    ///
    /// @return the list of collected [ParaRPr]
    public List<ParaRPr> getParaPrs() {
        return paraRPrs;
    }
}
