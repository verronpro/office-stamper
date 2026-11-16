package pro.verron.officestamper.docx4j11.openpackaging;

import org.docx4j.openpackaging.contenttype.ContentTypes;
import org.docx4j.openpackaging.packages.OpcPackage;
import org.docx4j.openpackaging.parts.DefaultXmlPart;
import org.docx4j.openpackaging.parts.Part;
import org.docx4j.openpackaging.parts.WordprocessingML.BinaryPartAbstractImage;
import org.docx4j.openpackaging.parts.relationships.RelationshipsPart;
import pro.verron.officestamper.utils.UtilsException;
import pro.verron.officestamper.docx4j11.image.ImgPart;
import pro.verron.officestamper.utils.svg.SvgUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.lang.ref.WeakReference;
import org.jspecify.annotations.Nullable;

import static org.docx4j.openpackaging.parts.WordprocessingML.BinaryPartAbstractImage.createImageName;
import static pro.verron.officestamper.utils.UtilsException.supply;
import static pro.verron.officestamper.docx4j11.image.ImgUtils.detectFormat;
import static pro.verron.officestamper.docx4j11.image.ImgUtils.supportedType;
import static pro.verron.officestamper.docx4j11.openpackaging.OpenpackagingFactory.setupRelationship;
import static pro.verron.officestamper.docx4j11.openpackaging.OpenpackagingUtils.createSvgPart;

/// Represents an open package that holds a reference to an [OpcPackage]
/// document and
/// a specific part of the package. This class provides utility methods to work
/// with the
/// package, such as searching for image parts.
///
/// All the document references carried by an [OpenPackage] are held weakly
/// (including the entries of the per-document instance pool): nothing here can
/// keep a stamped document alive once the caller has dropped it, which keeps
/// repeated stamping from accumulating documents in memory
/// (see github.com/verronpro/office-stamper#808). The document is guaranteed
/// alive while a resolution is in progress, because the caller passes it in.
///
/// @param <T> the type of the [OpcPackage] being managed
public final class OpenPackage<T extends OpcPackage> {
    /// The per-document instance pool. Keys are held WEAKLY: a pooled
    /// [OpcPackage] no longer referenced by the caller becomes collectable, so
    /// the pool cannot leak stamped documents (see
    /// github.com/verronpro/office-stamper#808).
    private static final Map<OpcPackage, Map<Part, OpenPackage>> pool =
            Collections.synchronizedMap(new WeakHashMap<>());
    private final Map<Integer, WeakReference<Part>> imgParts = new ConcurrentHashMap<>();
    private final WeakReference<T> documentRef;
    private final WeakReference<Part> partRef;

    /// Constructs a new instance of OpenPackage with the specified document and
    /// part.
    ///
    /// @param document the document object associated with this package
    /// @param part     the [Part] object representing a specific part of the
    ///  document
    public OpenPackage(T document, Part part) {
        this.documentRef = new WeakReference<>(document);
        this.partRef = new WeakReference<>(part);
        part.getPackage()
            .getParts()
            .getParts()
            .values()
            .forEach(this::hash);
    }

    /// Returns the document of this package, which is alive for the whole
    /// duration of a resolution.
    private T liveDocument() {
        var document = documentRef.get();
        if (document == null) throw new UtilsException(
                "The pooled OpenPackage outlived its document");
        return document;
    }

    /// Returns the part of this package, which is alive for the whole
    /// duration of a resolution.
    private Part part() {
        var part = partRef.get();
        if (part == null) throw new UtilsException(
                "The pooled OpenPackage outlived its document part");
        return part;
    }

    private void hash(Part part) {
        switch (part) {
            case DefaultXmlPart xmlPart -> {
                var extractedXml = OpenpackagingUtils.extractXml(xmlPart);
                var hashCode = extractedXml.hashCode();
                imgParts.put(hashCode, new WeakReference<>(xmlPart));
            }
            case BinaryPartAbstractImage imagePart -> {
                var extractedBytes = imagePart.getBytes();
                var hashCode = Arrays.hashCode(extractedBytes);
                imgParts.put(hashCode, new WeakReference<>(imagePart));
            }
            default -> { /* DO NOTHING */ }
        }
    }

    /// Returns the part registered under the given hash, or `null` when absent
    /// or collected.
    private @Nullable Part hashedPart(int hashCode) {
        var reference = imgParts.get(hashCode);
        return reference == null ? null : reference.get();
    }

    /// Returns an existing [OpenPackage] for the given document and part, or
    /// creates a new one if none exists. Pooled entries are keyed weakly: once the
    /// caller drops every reference to the document, its pool entry becomes
    /// collectable, so stamping many documents no longer accumulates them in memory.
    ///
    /// @param document the [OpcPackage] document
    /// @param part     the [Part] within the document
    /// @param <T>      the type of the [OpcPackage]
    ///
    /// @return an [OpenPackage] for the specified document and part
    public static <T extends OpcPackage> OpenPackage<T> getOrCreate(
            T document,
            Part part
    ) {
        // The inner map's keys must be weak as well: a Part strongly refers to
        // its package, and a strong key would keep the pooled document alive.
        //noinspection unchecked because the pool system ensure types respect
        return pool.computeIfAbsent(
                       document,
                       d -> Collections.synchronizedMap(new WeakHashMap<>()))
                   .computeIfAbsent(part, p -> new OpenPackage<>(document, p));
    }

    /// Finds an existing image part in the package that matches the given byte
    /// data, or creates a new one if no matching part is found or deduplication
    /// is disabled.
    ///
    /// @param bytes       a supplier providing the byte array containing
    /// image data
    /// @param deduplicate a boolean flag indicating whether to deduplicate by
    /// checking for an existing image part
    ///
    /// @return the found or newly created `ImgPart` containing the detected
    /// image format and its relationship
    public ImgPart findOrCreateImgPart(
            Supplier<byte[]> bytes,
            boolean deduplicate
    ) {
        if (deduplicate) {
            var foundImagePart = findImgPart(bytes.get());
            if (foundImagePart.isPresent()) return foundImagePart.get();
        }
        return newImgPart(bytes.get());
    }

    private Optional<ImgPart> findImgPart(byte[] bytes) {
        if (bytes.length == 0) throw new UtilsException(
                "Can't create image from empty byte " + "array");
        var format = detectFormat(bytes).orElseThrow(supply(
                "Could not detect a supported image type" + "."));
        var mimeType = supportedType(format.name()).orElseThrow(supply(
                "Unsupported image type:%s",
                format.name()));
        ensureHasRelationshipPart();
        var relationshipId = createRelationshipId();
        var ctm = document().getContentTypeManager();
        var isSvg = mimeType.equals(ContentTypes.IMAGE_SVG);
        if (isSvg) {
            var svgXml = OpenpackagingUtils.extractSvgXml(bytes, ctm);
            var svgXmlHashcode = svgXml.hashCode();
            var targetPart = hashedPart(svgXmlHashcode);
            if (targetPart != null) {
                var relationship = setupRelationship(part(),
                        targetPart,
                        relationshipId);
                return Optional.of(new ImgPart(format, relationship));
            }
        }
        else {
            var bytesHashcode = Arrays.hashCode(bytes);
            var targetPart = hashedPart(bytesHashcode);
            if (targetPart != null) {
                var relationship = setupRelationship(part(),
                        targetPart,
                        relationshipId);
                return Optional.of(new ImgPart(format, relationship));
            }
        }
        return Optional.empty();
    }

    private ImgPart newImgPart(byte[] bytes) {
        if (bytes.length == 0) throw new UtilsException(
                "Can't create image from empty byte " + "array");

        var optFormat = detectFormat(bytes);
        var format = optFormat.orElseThrow(() -> new UtilsException(
                "Could not detect a supported image type."));

        var optMimeType = supportedType(format.name());
        var mimeType = optMimeType.orElseThrow(() -> new UtilsException(
                "Unsupported image type"));

        ensureHasRelationshipPart();
        var relationshipId = createRelationshipId();
        var partName = createImageName(document(),
                part(),
                relationshipId,
                format.name());
        var ctm = document().getContentTypeManager();

        Part imgPart;
        if (mimeType.equals(ContentTypes.IMAGE_SVG)) {
            var document = SvgUtils.parseDocument(bytes);
            imgPart = createSvgPart(ctm, document, partName);
            hash(imgPart);
        }
        else {
            imgPart = OpenpackagingFactory.createImagePart(ctm,
                    bytes,
                    mimeType,
                    partName);
            hash(imgPart);
        }

        var relationship = setupRelationship(part(), imgPart, relationshipId);
        return new ImgPart(format, relationship);
    }

    private void ensureHasRelationshipPart() {
        if (part().getRelationshipsPart() == null)
            RelationshipsPart.createRelationshipsPartForPart(part());
    }

    private String createRelationshipId() {
        var relationshipsPart = part().getRelationshipsPart();
        return relationshipsPart.getNextId();
    }

    /// Retrieves the document object associated with this package, which is
    /// alive for the whole duration of a resolution.
    ///
    /// @return the document object of type T
    public T document() {return liveDocument();}

    @Override
    public String toString() {
        var document = documentRef.get();
        return "OpenPackage[document=%s, part=%s]".formatted(document,
                partRef.get());
    }

}
