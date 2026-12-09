package pro.verron.officestamper.docx;

import org.docx4j.TraversalUtil;
import org.docx4j.TraversalUtil.Callback;
import org.docx4j.jaxb.McMode;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.utils.TraversalUtilVisitor;

/// docx4j-flavor compatibility seam for JAXB tree traversal.
///
/// Since 17.2.0 docx4j visits only one branch of an `mc:AlternateContent` by
/// default. Editing visitors must opt into `McMode.ALL` so their changes reach
/// every branch, as they already do under docx4j 11. The flavor-neutral sources
/// compiled into both providers route traversal through this class.
public final class TraversalCompat {

    private TraversalCompat() {
        throw new IllegalStateException("Utility class shouldn't be instantiated");
    }

    /// Visits an arbitrary JAXB parent with the given visitor.
    public static void visit(Object parent, TraversalUtilVisitor<?> visitor) {
        TraversalUtil.visit(parent, visitor, McMode.ALL);
    }

    /// Visits a WordprocessingML package with the given visitor.
    public static void visit(WordprocessingMLPackage document, boolean bodyOnly, TraversalUtilVisitor<?> visitor) {
        TraversalUtil.visit(document, bodyOnly, visitor, McMode.ALL);
    }

    /// Visits an arbitrary JAXB parent with the given callback.
    public static void visit(Object parent, Callback callback) {
        TraversalUtil.visit(parent, callback, McMode.ALL);
    }

    /// Visits a WordprocessingML package with the given callback.
    public static void visit(WordprocessingMLPackage document, boolean bodyOnly, Callback callback) {
        TraversalUtil.visit(document, bodyOnly, callback, McMode.ALL);
    }
}
