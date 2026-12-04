package pro.verron.officestamper.docx4j11.test;

import org.docx4j.openpackaging.packages.PresentationMLPackage;
import org.junit.jupiter.api.Test;
import pro.verron.officestamper.api.OfficeStampers;
import pro.verron.officestamper.docx.PptxStamperProvider;
import pro.verron.officestamper.docx.experimental.PptxDocument;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Proves the format-aware discovery mechanism against the real ServiceLoader
/// of this provider module: the pptx provider is reachable by its format key,
/// docx selection keeps working through the same filtered path, an unsupported
/// format fails loudly while naming the discovered providers, and the
/// discovered stamper actually stamps a presentation.
class PptxStamperDiscoveryTest {

    @Test
    void pptxProviderIsDiscoverableByFormatKey() {
        var stamper = OfficeStampers.stamper("pptx");
        assertInstanceOf(PptxStamperProvider.class, stamper);
        assertEquals(Set.of("pptx"), stamper.formats());
    }

    @Test
    void docxStamperStillResolvesThroughFormatFiltering() {
        var stamper = OfficeStampers.docxStamper();
        assertTrue(stamper.formats()
                          .contains("docx"));
    }

    @Test
    void unsupportedFormatErrorListsDiscoveredProviders() {
        var e = assertThrows(IllegalStateException.class,
                             () -> OfficeStampers.stamper("xlsx"));
        assertTrue(e.getMessage()
                    .contains("DocxStamperProvider"));
        assertTrue(e.getMessage()
                    .contains("PptxStamperProvider"));
    }

    @Test
    void discoveredPptxStamperStampsAPresentation() throws Exception {
        var pkg = PresentationMLPackage.createPackage();
        var doc = new PptxDocument(pkg);
        var stamper = OfficeStampers.stamper("pptx");
        assertSame(doc, stamper.stamp(doc, new Object()));
    }
}
