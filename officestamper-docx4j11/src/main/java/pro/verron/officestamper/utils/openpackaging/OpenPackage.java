package pro.verron.officestamper.utils.openpackaging;

import org.docx4j.openpackaging.packages.OpcPackage;
import org.docx4j.openpackaging.parts.Part;

/// Deprecated compatibility shim: this type moved to
/// [pro.verron.officestamper.docx.openpackaging.OpenPackage] in the 4.0
/// two-module split. Update the import to the new location.
///
/// @param <T> the type of the wrapped OOXML package
/// @deprecated use [pro.verron.officestamper.docx.openpackaging.OpenPackage] instead.
@Deprecated(forRemoval = true)
@SuppressWarnings("squid:S2176") // intentional binary-compatibility shim: keeps the legacy simple name
public class OpenPackage<T extends OpcPackage>
        extends pro.verron.officestamper.docx.openpackaging.OpenPackage<T> {

    /// Creates a deprecated shim wrapping the given package and part.
    ///
    /// @param document the wrapped OOXML package
    /// @param part     the part the shim operates on
    public OpenPackage(T document, Part part) {
        super(document, part);
    }
}
