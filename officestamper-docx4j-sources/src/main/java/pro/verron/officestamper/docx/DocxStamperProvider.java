package pro.verron.officestamper.docx;

import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.OfficeStamper;

/// ServiceLoader provider for the docx4j 11 implementation of the OfficeStamper SPI.
///
/// Registered in `META-INF/services/pro.verron.officestamper.api.OfficeStamper` and in the module
/// descriptor; loaded by [pro.verron.officestamper.api.OfficeStampers#docxStamper].
///
/// @author Joseph Verron
/// @since 1.9.0
public class DocxStamperProvider
        implements OfficeStamper {

    /// Creates the docx4j 11 ServiceLoader provider.
    public DocxStamperProvider() {
        // Empty on purpose: no state to initialize.
    }

    private final OfficeStamper delegate =
            pro.verron.officestamper.preset.OfficeStampers.docxStamper(DocxOfficeStampers.full());

    @Override
    public OfficeDocument stamp(OfficeDocument document, Object contextRoot) {
        return delegate.stamp(document, contextRoot);
    }
}
