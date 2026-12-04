package pro.verron.officestamper.api;

import java.util.Collection;
import java.util.List;
import java.util.ServiceLoader;
import java.util.stream.Collectors;

/// Factory for obtaining a configured [OfficeStamper]. Concrete implementations
/// are discovered at runtime via [ServiceLoader], so the docx4j (or any other
/// OOXML) dependency lives entirely in a separate provider module and can be
/// swapped or removed without touching caller code.
///
/// Discovery is format-aware: each provider declares the formats it supports
/// through [OfficeStamper#formats()], and [#stamper(String)] selects the one
/// matching the requested format key.
///
/// Example: a user adds `officestamper-docx4j11` to their dependencies
/// and calls [#docxStamper()]; to drop docx4j entirely they remove that
/// module and supply a different provider.
public final class OfficeStampers {

    private OfficeStampers() {
    }

    /// Returns an [OfficeStamper] able to stamp docx templates, discovered
    /// among the implementations available on the module / class path.
    ///
    /// @return a docx4j-free office stamper for docx templates
    /// @throws IllegalStateException if no provider is registered at all, if
    ///                               no provider supports the docx format, or
    ///                               if several providers claim the docx format
    public static OfficeStamper docxStamper() {
        return stamper("docx");
    }

    /// Returns an [OfficeStamper] able to stamp templates of the given format,
    /// discovered among the implementations available on the module / class
    /// path. Format keys are the lowercase keys used by
    /// [OfficeStamper#formats()] (e.g. `"docx"`, `"pptx"`).
    ///
    /// @param format the template format key to look up
    /// @return a docx4j-free office stamper for the requested format
    /// @throws IllegalStateException if no provider is registered at all, if
    ///                               no provider supports the requested format,
    ///                               or if several providers claim the same
    ///                               format (ambiguous selection — use the
    ///                               provider module's explicit factory instead)
    public static OfficeStamper stamper(String format) {
        List<OfficeStamper> providers = ServiceLoader.load(OfficeStamper.class)
                                                     .stream()
                                                     .map(ServiceLoader.Provider::get)
                                                     .toList();
        return select(providers, format);
    }

    /// Selection helper shared by the discovery entry points. Package-private
    /// so tests can exercise the three failure modes without a real
    /// ServiceLoader.
    static OfficeStamper select(Collection<OfficeStamper> providers, String format) {
        if (providers.isEmpty())
            throw new IllegalStateException(
                    "No OfficeStamper provider found on the classpath. " +
                    "Add a provider module such as officestamper-docx4j11.");
        var matching = providers.stream()
                                .filter(provider -> provider.formats()
                                                            .contains(format))
                                .toList();
        if (matching.isEmpty())
            throw new IllegalStateException(
                    "No OfficeStamper provider supports the \"" + format +
                    "\" format. Discovered providers: " + describe(providers) +
                    ". Add a provider module supporting that format, or use the " +
                    "explicit factory of the module you already have.");
        if (matching.size() > 1)
            throw new IllegalStateException(
                    "Ambiguous OfficeStamper selection: " + matching.size() +
                    " providers claim the \"" + format + "\" format: " +
                    describe(matching) +
                    ". Use the explicit factory of one provider module instead " +
                    "of discovery.");
        return matching.getFirst();
    }

    private static String describe(Collection<OfficeStamper> providers) {
        return providers.stream()
                        .map(provider -> provider.getClass()
                                                 .getName() + " (formats: " +
                                        String.join(", ", provider.formats()) + ")")
                        .collect(Collectors.joining("; ", "[", "]"));
    }
}
