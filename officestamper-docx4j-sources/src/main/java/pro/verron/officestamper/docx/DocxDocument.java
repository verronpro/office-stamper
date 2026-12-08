package pro.verron.officestamper.docx;

import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.ContentAccessor;
import org.docx4j.openpackaging.parts.JaxbXmlPart;
import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.OfficePart;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/// docx4j 11 implementation of [OfficeDocument].
///
/// @param pkg the wrapped WordprocessingMLPackage
public record DocxDocument(WordprocessingMLPackage pkg) implements OfficeDocument {

    /// Loads a document from the given stream.
    ///
    /// @param in the stream to read the DOCX from
    /// @return the loaded document
    /// @throws IOException if the stream cannot be parsed as a DOCX
    public static DocxDocument load(InputStream in) throws IOException {
        try {
            return new DocxDocument(WordprocessingMLPackage.load(in));
        } catch (Exception e) {
            throw new IOException("Failed to load DOCX", e);
        }
    }

    @Override
    public OfficePart mainPart() {
        return new DocxPart(pkg.getMainDocumentPart(), this);
    }

    @Override
    public List<OfficePart> parts() {
        var result = new ArrayList<OfficePart>();
        for (var part : pkg.getParts().getParts().values()) {
            if (part instanceof JaxbXmlPart jaxb && jaxb instanceof ContentAccessor) {
                result.add(new DocxPart(jaxb, this));
            }
        }
        return List.copyOf(result);
    }

    @Override
    public void save(OutputStream out) throws IOException {
        try {
            pkg.save(out);
        } catch (Exception e) {
            throw new IOException("Failed to save DOCX", e);
        }
    }

    @Override
    public <T> T unwrap(Class<T> type) {
        if (type.isInstance(pkg)) return type.cast(pkg);
        throw new IllegalArgumentException("Cannot unwrap OfficeDocument as " + type.getName());
    }
}
