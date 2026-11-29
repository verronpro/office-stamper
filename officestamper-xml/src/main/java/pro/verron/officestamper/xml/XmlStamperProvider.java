package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.OfficeStamper;

/// ServiceLoader provider for the makeshift raw-XML implementation of the OfficeStamper SPI.
///
/// Registered in `META-INF/services/pro.verron.officestamper.api.OfficeStamper` and in the
/// module descriptor; loaded by [pro.verron.officestamper.api.OfficeStampers#docxStamper].
public class XmlStamperProvider
        implements OfficeStamper {

    /// Creates the raw-XML ServiceLoader provider.
    public XmlStamperProvider() {
        // Empty on purpose: no state to initialize.
    }

    private final OfficeStamper delegate =
            pro.verron.officestamper.preset.OfficeStampers.docxStamper(XmlOfficeStampers.full());

    @Override
    public OfficeDocument stamp(OfficeDocument document, Object contextRoot) {
        return delegate.stamp(document, contextRoot);
    }
}
