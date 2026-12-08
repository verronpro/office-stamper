package pro.verron.officestamper.test;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static java.util.regex.Pattern.DOTALL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Pins the classpath-mode ServiceLoader registration of the docx4j provider
/// module running this test. The module descriptor's `provides` clause serves
/// only the module path (where surefire runs), while every plain-classpath
/// Maven user is served by the `META-INF/services` file. A provider declared
/// in the descriptor but missing from that file is invisible to module-path
/// tests, so this mirrors the descriptor against the file content directly.
/// Missed here once for `PptxStamperProvider`: `stamper("pptx")` worked in
/// surefire and threw for real users.
class ServiceProviderRegistrationTest {

    private static final Path SERVICES_FILE = Path.of("src", "main", "resources",
            "META-INF", "services", "pro.verron.officestamper.api.OfficeStamper");

    private static final Path MODULE_INFO = Path.of("src", "main", "java",
            "module-info.java");

    private static final Pattern PROVIDES_OFFICE_STAMPER = Pattern.compile(
            "provides\\s+[\\w.]+\\.OfficeStamper\\s+with\\s+([^;]+);", DOTALL);

    private static final Pattern FQCN = Pattern.compile("[A-Za-z_$][\\w.$]*");

    @Test
    void servicesFileMirrorsTheModuleDescriptorProviders() throws IOException {
        assertTrue(Files.isRegularFile(SERVICES_FILE),
                   SERVICES_FILE + " must exist: it is the only registration " +
                   "seen by plain-classpath users");
        List<String> registered = Files.readAllLines(SERVICES_FILE)
                                       .stream()
                                       .map(String::strip)
                                       .filter(line -> !line.isEmpty())
                                       .toList();
        assertFalse(registered.isEmpty(), "services file must register at least one provider");
        for (String line : registered)
            assertTrue(FQCN.matcher(line)
                           .matches(),
                       "each line must be a provider class name, got: " + line);

        String descriptor = Files.readString(MODULE_INFO);
        List<String> declared = PROVIDES_OFFICE_STAMPER.matcher(descriptor)
                                                       .results()
                                                       .flatMap(result -> Pattern.compile(",")
                                                               .splitAsStream(result.group(1)))
                                                       .map(String::strip)
                                                       .toList();
        assertFalse(declared.isEmpty(), "module descriptor must provide an OfficeStamper");
        assertEquals(declared.stream().distinct().toList(), registered.stream().distinct().toList(),
                     "META-INF/services registrations must mirror the module " +
                     "descriptor's OfficeStamper providers exactly");
    }
}
