package pro.verron.officestamper.test.utils;

import org.docx4j.openpackaging.exceptions.Docx4JException;
import org.docx4j.openpackaging.packages.OpcPackage;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pro.verron.asciidoc.docx.DocxCompiler;
import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.OfficeStamperConfiguration;
import pro.verron.officestamper.api.OfficeStamperException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static pro.verron.officestamper.preset.OfficeStampers.docxStamper;
import static pro.verron.officestamper.test.utils.ContextFactory.mapContextFactory;
import static pro.verron.officestamper.test.utils.OfficeStamperTestBase.toAsciidoc;
import static pro.verron.officestamper.test.utils.ContextFactory.objectContextFactory;

public class OfficeStamperTestBase {
    private static final Logger log = LoggerFactory.getLogger(OfficeStamperTestBase.class);
    private static final Pattern IMAGE_RELATIONSHIP_ID = Pattern.compile("image:rId\\d+");

    /// Renders the stamped document without section-layout noise: asciidoc
    /// 4.0.0 emits a `[section-properties]` block per section by default, and
    /// stamper tests do not verify page geometry.
    public static String toAsciidoc(WordprocessingMLPackage pkg) {
        return toAsciidoc(pkg, false);
    }

    /// Same as [#toAsciidoc(WordprocessingMLPackage)] with control over
    /// comment emission, mirroring the asciidoc compiler's 2-arg overload.
    public static String toAsciidoc(WordprocessingMLPackage pkg, boolean skipComments) {
        return DocxCompiler.toAsciidoc(pkg, skipComments, false);
    }

    /// Renders a docx4j-free [OfficeDocument] (e.g. the result of a stamper call).
    public static String toAsciidoc(OfficeDocument doc) {
        return toAsciidoc(doc.unwrap(WordprocessingMLPackage.class), false);
    }

    /// Renders a docx4j-free [OfficeDocument] with control over comment emission.
    public static String toAsciidoc(OfficeDocument doc, boolean skipComments) {
        return toAsciidoc(doc.unwrap(WordprocessingMLPackage.class), skipComments);
    }

    /// Canonicalizes image relationship ids by first appearance so assertions do
    /// not depend on the raw `rId` numbers a given docx4j flavor allocates.
    public static String canonicalizeImageRelationshipIds(String asciidoc) {
        var canonicalIds = new HashMap<String, String>();
        var matcher = IMAGE_RELATIONSHIP_ID.matcher(asciidoc);
        var result = new StringBuffer();
        while (matcher.find()) {
            var id = matcher.group();
            var canonical = canonicalIds.get(id);
            if (canonical == null) {
                canonical = "image:rId" + (canonicalIds.size() + 1);
                canonicalIds.put(id, canonical);
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(canonical));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    protected static Stream<ContextFactory> factories() {
        return Stream.of(objectContextFactory(), mapContextFactory());
    }

    protected void testStamper(
            OfficeStamperConfiguration config,
            Object context,
            OfficeDocument template,
            String expected
    ) {
        var stamper = docxStamper(config);
        var stamped = stamper.stamp(template, context);
        OfficeStamperTestBase.writeOutputFile(stamped);
        var actual = toAsciidoc(stamped);
        assertEquals(expected.replace("\r\n", "\n"), actual.replace("\r\n", "\n"));
    }

    private static void writeOutputFile(OfficeDocument doc) {
        writeOutputFile(doc.unwrap(OpcPackage.class));
    }

    private static void writeOutputFile(OpcPackage opcPackage) {
        var keepOutputFile = System.getenv("keepOutputFile");
        var parsedBoolean = Boolean.parseBoolean(keepOutputFile);
        if (!parsedBoolean) return;
        var tempFile = createTempFile();
        log.info("Write to {}", tempFile.toString());
        writeFile(opcPackage, tempFile);
    }

    private static Path createTempFile() {
        try {
            return Files.createTempFile("stamper", ".docx");
        } catch (IOException e) {
            throw new OfficeStamperException(e);
        }
    }

    private static void writeFile(OpcPackage opcPackage, Path tempFile) {
        try {
            opcPackage.save(tempFile.toFile());
        } catch (Docx4JException e) {
            throw new OfficeStamperException(e);
        }
    }
}
