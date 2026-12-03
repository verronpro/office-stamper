package pro.verron.officestamper.xml.preset;

import pro.verron.officestamper.api.OfficeDocument;
import pro.verron.officestamper.api.OfficeStamperException;
import pro.verron.officestamper.api.PreProcessor;
import pro.verron.officestamper.xml.Ooxml;
import pro.verron.officestamper.xml.XmlDocument;
import pro.verron.officestamper.xml.XmlElement;
import pro.verron.officestamper.xml.XmlSplicer;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;

import static java.util.Comparator.comparingInt;

/// The makeshift raw-XML counterpart of the docx provider's placeholder hooker: wraps every
/// placeholder of every paragraph into a hook smart tag, in a single left-to-right pass with
/// brace balancing, so the engine can process them later.
///
/// ## Brace balancing
///
/// A placeholder ends at the closing brace that *balances* its opening brace, not at the first
/// closing brace encountered; braces nested inside the placeholder are part of the expression.
///
/// ## Malformed placeholders
///
/// An opening delimiter that is never balanced spans the remainder of the paragraph and is
/// captured verbatim, delimiters included, so the engine reports it as unparseable.
///
/// ## Single pass
///
/// All delimiters are matched in one left-to-right pass, and scanning resumes *after* each
/// placeholder that has been wrapped; a placeholder nested inside another one is part of the
/// outer expression and is never wrapped on its own.
public class XmlPlaceholderHooker
        implements PreProcessor {

    private static final char OPENING_BRACE = '{';
    private static final char CLOSING_BRACE = '}';

    private final SequencedMap<String, String> elementByOpening;

    /// Constructs a new [XmlPlaceholderHooker] recognizing a single opening delimiter.
    ///
    /// @param opening the literal opening delimiter of a placeholder, for instance `${` or `#{`.
    ///         It must end with an opening brace.
    /// @param element the value of the smart tag's `type` attribute for matching placeholders.
    public XmlPlaceholderHooker(String opening, String element) {
        this(Map.of(opening, element));
    }

    /// Constructs a new [XmlPlaceholderHooker] recognizing several opening delimiters in a
    /// single pass.
    ///
    /// @param elementByOpening the smart tag `type` to use for each literal opening delimiter.
    ///         Every delimiter must end with an opening brace. When several delimiters could
    ///         match at the same position, the longest one wins.
    public XmlPlaceholderHooker(Map<String, String> elementByOpening) {
        this.elementByOpening = elementByOpening.entrySet()
                                                .stream()
                                                .sorted(comparingInt(
                                                        (Map.Entry<String, String> e) -> e.getKey()
                                                                                          .length())
                                                        .reversed())
                                                .collect(LinkedHashMap::new,
                                                        (map, e) -> map.put(validate(e.getKey()),
                                                                e.getValue()),
                                                        LinkedHashMap::putAll);
    }

    private static String validate(String opening) {
        if (opening.isEmpty() || opening.charAt(opening.length() - 1) != OPENING_BRACE)
            throw new OfficeStamperException(
                    "A placeholder opening delimiter must end with '%c', but was '%s'".formatted(
                            OPENING_BRACE, opening));
        return opening;
    }

    @Override
    public void process(OfficeDocument document) {
        var doc = document.unwrap(XmlDocument.class);
        var paragraphs = pro.verron.officestamper.xml.XmlPart.paragraphs(doc.documentDom());
        for (var paragraph : paragraphs) hook(paragraph);
    }

    /// Wraps every placeholder of the given paragraph with a smart tag, in a single
    /// left-to-right pass.
    ///
    /// @param paragraph the paragraph whose placeholders are wrapped
    private void hook(org.w3c.dom.Element paragraph) {
        var text = XmlElement.textOf(paragraph);
        var cursor = 0;
        while (cursor < text.length()) {
            var opening = openingAt(text, cursor);
            if (opening.isEmpty()) {
                cursor++;
                continue;
            }
            var delimiter = opening.get();
            var placeholder = scan(text, cursor, delimiter);
            var expression = placeholder.expression();
            org.w3c.dom.Node tag = Ooxml.newSmartTag(paragraph.getOwnerDocument(),
                    elementByOpening.get(delimiter), expression);
            XmlSplicer.replaceSpan(paragraph, cursor, placeholder.end(), List.of(tag));
            // The tag holds exactly the expression, delimiters stripped, so scanning resumes
            // right after it.
            cursor += expression.length();
            text = XmlElement.textOf(paragraph);
        }
    }

    /// Returns the opening delimiter starting at the given index, if any.
    ///
    /// @param text the text scanned for an opening delimiter
    /// @param index the index the delimiter must start at
    /// @return the longest opening delimiter starting at the index, or empty when none matches
    private Optional<String> openingAt(String text, int index) {
        return elementByOpening.keySet()
                               .stream()
                               .filter(opening -> text.startsWith(opening, index))
                               .findFirst();
    }

    /// Scans a placeholder starting at `start`, balancing nested braces.
    ///
    /// When the opening brace is balanced, the placeholder stops right after the matching
    /// closing brace and the expression excludes both delimiters. When it is never balanced, the
    /// placeholder is malformed: it spans the rest of the text and the expression keeps the
    /// delimiters, so that the engine reports it as unparseable.
    ///
    /// @param text the text holding the placeholder
    /// @param start the index the placeholder's opening delimiter starts at
    /// @param opening the opening delimiter of the placeholder
    /// @return the located placeholder, spanning the text up to the balanced closing brace
    private static Placeholder scan(String text, int start, String opening) {
        var depth = 1;
        for (var index = start + opening.length(); index < text.length(); index++) {
            var character = text.charAt(index);
            if (character == OPENING_BRACE) depth++;
            else if (character == CLOSING_BRACE && --depth == 0)
                return new Placeholder(index + 1, text.substring(start + opening.length(), index));
        }
        return new Placeholder(text.length(), text.substring(start));
    }

    /// A placeholder located in a paragraph's text.
    ///
    /// @param end        the index right after the placeholder.
    /// @param expression the expression the smart tag will carry.
    private record Placeholder(int end, String expression) {}
}
