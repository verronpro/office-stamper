package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.OfficePart;
import pro.verron.officestamper.api.OfficeStamperException;

import org.jspecify.annotations.Nullable;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/// docx4j-free [OfficeDocument] implementation over the raw OOXML zip: `word/document.xml`
/// (and `word/comments.xml` when present) are parsed into w3c.dom documents, every other zip
/// entry is carried through byte-for-byte, and [#save] re-serializes the parsed parts back
/// into the archive. Makeshift: only these two parts are modeled.
public final class XmlDocument
        implements OfficeDocument {

    /// The archive path of the main document part.
    private static final String DOCUMENT_PART = "word/document.xml";

    /// The archive path of the comments part.
    private static final String COMMENTS_PART = "word/comments.xml";

    private final Map<String, byte[]> otherEntries;
    private final Document documentDom;
    private final org.w3c.dom.@Nullable Document commentsDom;

    private XmlDocument(
            Map<String, byte[]> otherEntries,
            Document documentDom,
            org.w3c.dom.@Nullable Document commentsDom
    ) {
        this.otherEntries = otherEntries;
        this.documentDom = documentDom;
        this.commentsDom = commentsDom;
    }

    /// Loads a docx archive from the given stream, parsing the main document part and, when
    /// present, the comments part into w3c.dom documents.
    ///
    /// @param in the docx archive
    /// @return the loaded document
    public static XmlDocument load(InputStream in) {
        var otherEntries = new LinkedHashMap<String, byte[]>();
        Document documentDom = null;
        org.w3c.dom.Document commentsDom = null;
        try (var zip = new ZipInputStream(in)) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
                var bytes = zip.readAllBytes();
                if (DOCUMENT_PART.equals(entry.getName())) {
                    documentDom = parse(bytes);
                }
                else if (COMMENTS_PART.equals(entry.getName())) {
                    commentsDom = parse(bytes);
                }
                else {
                    otherEntries.put(entry.getName(), bytes);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read the docx archive", e);
        }
        if (documentDom == null) throw new OfficeStamperException(
                "The docx archive carries no word/document.xml part");
        return new XmlDocument(otherEntries, documentDom, commentsDom);
    }

    private static Document parse(byte[] bytes) {
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return factory.newDocumentBuilder()
                          .parse(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            throw new OfficeStamperException("Failed to parse an OOXML part", e);
        }
    }

    private static byte[] serialize(Document dom) {
        try {
            var transformer = TransformerFactory.newInstance()
                                                .newTransformer();
            transformer.setOutputProperty(OutputKeys.STANDALONE, "yes");
            var bytes = new ByteArrayOutputStream();
            var result = new StreamResult(bytes);
            transformer.transform(new DOMSource(dom), result);
            return bytes.toByteArray();
        } catch (Exception e) {
            throw new OfficeStamperException("Failed to serialize an OOXML part", e);
        }
    }

    @Override
    public OfficePart mainPart() {
        return new XmlPart(this, DOCUMENT_PART, documentDom.getDocumentElement());
    }

    @Override
    public List<OfficePart> parts() {
        return List.of(mainPart());
    }

    @Override
    public void save(OutputStream out) throws IOException {
        try (var zip = new ZipOutputStream(out)) {
            var parts = new LinkedHashMap<String, Document>();
            parts.put(DOCUMENT_PART, documentDom);
            if (commentsDom != null) parts.put(COMMENTS_PART, commentsDom);
            for (var entry : otherEntries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
            }
            for (var entry : parts.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(serialize(entry.getValue()));
            }
        }
    }

    @Override
    public <T> T unwrap(Class<T> type) {
        if (type.isInstance(this)) return type.cast(this);
        throw new OfficeStamperException(
                "The makeshift raw-XML provider exposes no native document types");
    }

    /// Returns the w3c.dom document of the main part (package-visible: the provider's own
    /// pre-/post-processors manipulate the raw DOM directly).
    ///
    /// @return the parsed main document part
    public Document documentDom() {
        return documentDom;
    }

    /// Returns the w3c.dom document of the comments part, or `null` when the archive carries
    /// no comments part.
    ///
    /// @return the parsed comments part, or `null` when the archive carries none
    public org.w3c.dom.@Nullable Document commentsDom() {
        return commentsDom;
    }
}
