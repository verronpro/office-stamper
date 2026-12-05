package pro.verron.officestamper.api;

import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Exercises the format-aware selection logic of {@link OfficeStampers}
/// directly (via its package-private select helper), covering the three
/// failure modes and the happy path without a real ServiceLoader.
///
/// Public so the site's test-javadoc report finds a documented type in this
/// module's test sources.
public class OfficeStampersTest {

    private static OfficeStamper stamper(Set<String> formats) {
        return new OfficeStamper() {
            @Override
            public OfficeDocument stamp(@NonNull OfficeDocument template,
                                        @NonNull Object context) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Set<String> formats() {
                return formats;
            }
        };
    }

    @Test
    void defaultFormatsIsDocx() {
        var legacy = new OfficeStamper() {
            @Override
            public OfficeDocument stamp(@NonNull OfficeDocument template,
                                        @NonNull Object context) {
                throw new UnsupportedOperationException();
            }
        };
        assertEquals(Set.of("docx"), legacy.formats());
    }

    @Test
    void selectThrowsWhenNoProviderIsRegistered() {
        var e = assertThrows(IllegalStateException.class,
                             () -> OfficeStampers.select(List.of(), "docx"));
        assertTrue(e.getMessage()
                    .contains("No OfficeStamper provider found"));
    }

    @Test
    void selectThrowsAndListsProvidersWhenFormatIsUnsupported() {
        var providers = List.of(stamper(Set.of("docx")));
        var e = assertThrows(IllegalStateException.class,
                             () -> OfficeStampers.select(providers, "pptx"));
        assertTrue(e.getMessage()
                    .contains("pptx"));
        assertTrue(e.getMessage()
                    .contains("formats: docx"));
    }

    @Test
    void selectReturnsTheSingleMatchingProvider() {
        var docx = stamper(Set.of("docx"));
        var pptx = stamper(Set.of("pptx"));
        assertSame(docx, OfficeStampers.select(List.of(pptx, docx), "docx"));
        assertSame(pptx, OfficeStampers.select(List.of(pptx, docx), "pptx"));
    }

    @Test
    void selectThrowsOnAmbiguity() {
        var a = stamper(Set.of("docx"));
        var b = stamper(Set.of("docx", "pptx"));
        var providers = List.of(a, b);
        var e = assertThrows(IllegalStateException.class,
                             () -> OfficeStampers.select(providers, "docx"));
        assertTrue(e.getMessage()
                    .contains("Ambiguous"));
        assertTrue(e.getMessage()
                    .contains("explicit factory"));
    }
}
