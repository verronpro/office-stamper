package pro.verron.officestamper.docx;

import org.jspecify.annotations.NonNull;
import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.OfficeStamper;
import pro.verron.officestamper.docx.experimental.PowerpointStamper;

import java.util.Set;

/// ServiceLoader provider for the PowerPoint implementation of the OfficeStamper SPI.
///
/// Registered in the module descriptors of the docx4j 11 and 17 provider
/// modules (alongside [DocxStamperProvider]); loaded by
/// [pro.verron.officestamper.api.OfficeStampers#stamper(String)] with the
/// `"pptx"` format key.
///
/// @author Joseph Verron
/// @since 4.0.0
public class PptxStamperProvider
        implements OfficeStamper {

    /// Creates the PowerPoint ServiceLoader provider.
    public PptxStamperProvider() {
        // Empty on purpose: no state to initialize.
    }

    private final OfficeStamper delegate = new PowerpointStamper();

    @Override
    public OfficeDocument stamp(@NonNull OfficeDocument document,
                                @NonNull Object contextRoot) {
        return delegate.stamp(document, contextRoot);
    }

    @Override
    public Set<String> formats() {
        return Set.of("pptx");
    }
}
