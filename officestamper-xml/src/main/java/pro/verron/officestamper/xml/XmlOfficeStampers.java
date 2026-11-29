package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.OfficeStamperConfiguration;
import pro.verron.officestamper.api.OfficeStamperException;
import pro.verron.officestamper.api.StreamStamper;
import pro.verron.officestamper.preset.OfficeStampers;
import pro.verron.officestamper.preset.OfficeStamperConfigurations;
import pro.verron.officestamper.xml.preset.XmlCommentHooker;
import pro.verron.officestamper.xml.preset.XmlCommentRemover;
import pro.verron.officestamper.xml.preset.XmlHookRemover;
import pro.verron.officestamper.xml.preset.XmlPlaceholderHooker;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/// Entry point for stamping DOCX documents with the makeshift raw-XML provider. Composes the
/// docx4j-free configuration presets with the raw-XML placeholder/comment preparation and
/// cleanup processors, and provides the stream-based stamping facade.
///
/// The standard preset is intentionally docx4j-free, so it composes here unchanged; the
/// docx4j-coupled processors (image resolver, repeat processors, proofErr/language cleanup) are
/// deliberately absent from this provider.
public final class XmlOfficeStampers {

    private XmlOfficeStampers() {
        throw new OfficeStamperException("XmlOfficeStampers cannot be instantiated");
    }

    /// Creates a default standard stream stamper for DOCX templates.
    ///
    /// @return a stamper reading DOCX templates from streams
    public static StreamStamper docxStamper() {
        return docxStamper(standard());
    }

    /// Creates a stream stamper for DOCX templates from the given configuration.
    ///
    /// @param configuration the configuration to use for this stamper
    /// @return a stamper reading DOCX templates from streams
    public static StreamStamper docxStamper(OfficeStamperConfiguration configuration) {
        var stamper = OfficeStampers.docxStamper(configuration);
        return new StreamStamper(XmlOfficeStampers::load, stamper, XmlOfficeStampers::save);
    }

    /// Applies the makeshift raw-XML processors of the presets to a configuration: placeholder
    /// and comment preparation, tag/comment cleanup.
    ///
    /// @param configuration the configuration to enhance
    /// @return the same configuration instance, enhanced
    public static OfficeStamperConfiguration withXmlProcessors(OfficeStamperConfiguration configuration) {
        configuration.addPreprocessor(new XmlPlaceholderHooker("${", "placeholder"));
        configuration.addPreprocessor(new XmlPlaceholderHooker("#{", "inlineProcessor"));
        configuration.addPreprocessor(new XmlCommentHooker());
        configuration.addPostprocessor(new XmlHookRemover("officestamper"));
        configuration.addPostprocessor(new XmlCommentRemover());
        return configuration;
    }

    /// Equivalent of the standard preset: the docx4j-free standard processors plus the raw-XML
    /// placeholder/comment preparation and cleanup.
    ///
    /// @return a standard configured [OfficeStamperConfiguration]
    public static OfficeStamperConfiguration standard() {
        return withXmlProcessors(OfficeStamperConfigurations.standard());
    }

    /// Equivalent of the full preset (identical to [XmlOfficeStampers#standard] here: the
    /// docx4j-coupled extras of the docx provider's full preset have no raw-XML counterpart).
    ///
    /// @return a fully configured [OfficeStamperConfiguration]
    public static OfficeStamperConfiguration full() {
        return withXmlProcessors(OfficeStamperConfigurations.full());
    }

    /// Equivalent of the minimal preset: the raw-XML placeholder/comment preparation and
    /// cleanup on the docx4j-free minimal base.
    ///
    /// @return a minimally configured [OfficeStamperConfiguration]
    public static OfficeStamperConfiguration minimal() {
        return withXmlProcessors(OfficeStamperConfigurations.minimal());
    }

    private static OfficeDocument load(InputStream in) {
        return XmlDocument.load(in);
    }

    private static void save(OfficeDocument document, OutputStream out) {
        try {
            document.save(out);
        } catch (IOException e) {
            throw new OfficeStamperException("Failed to save DOCX", e);
        }
    }
}
