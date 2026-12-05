package pro.verron.officestamper.xml.test;

import org.junit.jupiter.api.Test;
import pro.verron.officestamper.xml.XmlOfficeStampers;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Validates the makeshift raw-XML provider end to end through the stream stamper: proves the
/// decoupled engine + provider SPI is sufficient to stamp documents by manipulating the OOXML
/// XML directly, without docx4j.
///
/// Public so the site's test-javadoc report finds a documented type in this
/// module's test sources.
public class XmlStamperTest {

    private static final String W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";

    private static String document(String body) {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <w:document xmlns:w="%s"><w:body>%s</w:body></w:document>"""
                .formatted(W, body);
    }

    private static String comments(String expression) {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <w:comments xmlns:w="%s"><w:comment w:id="0" w:author="tester"><w:p><w:r><w:t xml:space="preserve">%s</w:t></w:r></w:p></w:comment></w:comments>"""
                .formatted(W, expression);
    }

    private static byte[] docx(String documentBody, String commentsXml) {
        var bos = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(bos)) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write(document(documentBody)
                              .getBytes(UTF_8));
            if (commentsXml != null) {
                zip.putNextEntry(new ZipEntry("word/comments.xml"));
                zip.write(commentsXml.getBytes(UTF_8));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bos.toByteArray();
    }

    private static String stamp(byte[] template, Object context) {
        var out = new ByteArrayOutputStream();
        XmlOfficeStampers.docxStamper()
                         .stamp(new ByteArrayInputStream(template), context, out);
        return documentXml(out.toByteArray());
    }

    /// Extracts the stamped `word/document.xml` from the output archive (the zip is deflate-
    /// compressed, so assertions run against the XML part, not the archive bytes).
    private static String documentXml(byte[] docx) {
        try (var zip = new ZipInputStream(new ByteArrayInputStream(docx))) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
                if ("word/document.xml".equals(entry.getName())) {
                    return new String(zip.readAllBytes(), UTF_8);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return "";
    }

    @Test
    void placeholderIsReplaced() {
        var template = docx("""
                <w:p><w:r><w:t>Hello </w:t></w:r><w:r><w:t xml:space="preserve">${name}!</w:t></w:r></w:p>
                """, null);
        var stamped = stamp(template, Map.of("name", "world"));
        assertTrue(stamped.contains("Hello "), stamped);
        assertTrue(stamped.contains("world"), stamped);
        assertFalse(stamped.contains("${"), stamped);
        assertFalse(stamped.contains("name"), stamped);
    }

    @Test
    void inlineDisplayIfFalseRemovesParagraph() {
        var template = docx("""
                <w:p><w:r><w:t>keep me</w:t></w:r></w:p>
                <w:p><w:r><w:t>#{displayParagraphIf(false)}</w:t></w:r><w:r><w:t>drop me</w:t></w:r></w:p>
                """, null);
        var stamped = stamp(template, Map.of());
        assertTrue(stamped.contains("keep me"), stamped);
        assertFalse(stamped.contains("drop me"), stamped);
        assertFalse(stamped.contains("smartTag"), stamped);
    }

    @Test
    void inlineDisplayIfTrueKeepsParagraph() {
        var template = docx("""
                <w:p><w:r><w:t>#{displayParagraphIf(true)}</w:t></w:r><w:r><w:t>kept words</w:t></w:r></w:p>
                """, null);
        var stamped = stamp(template, Map.of());
        assertTrue(stamped.contains("kept words"), stamped);
        assertFalse(stamped.contains("smartTag"), stamped);
        assertFalse(stamped.contains("displayParagraphIf"), stamped);
    }

    @Test
    void commentDisplayIfFalseRemovesParagraph() {
        var template = docx("""
                <w:p><w:r><w:t>keep me</w:t></w:r></w:p>
                <w:p><w:commentRangeStart w:id="0"/><w:r><w:t>drop me</w:t></w:r><w:commentRangeEnd w:id="0"/><w:r><w:commentReference w:id="0"/></w:r></w:p>
                """, comments("displayParagraphIf(false)"));
        var stamped = stamp(template, Map.of());
        assertTrue(stamped.contains("keep me"), stamped);
        assertFalse(stamped.contains("drop me"), stamped);
        assertFalse(stamped.contains("commentRange"), stamped);
    }

    @Test
    void commentDisplayIfTrueKeepsParagraphAndStripsMarkers() {
        var template = docx("""
                <w:p><w:commentRangeStart w:id="0"/><w:r><w:t>kept words</w:t></w:r><w:commentRangeEnd w:id="0"/><w:r><w:commentReference w:id="0"/></w:r></w:p>
                """, comments("displayParagraphIf(true)"));
        var stamped = stamp(template, Map.of());
        assertTrue(stamped.contains("kept words"), stamped);
        assertFalse(stamped.contains("commentRange"), stamped);
        assertFalse(stamped.contains("smartTag"), stamped);
        assertFalse(stamped.contains("displayParagraphIf"), stamped);
    }
}
