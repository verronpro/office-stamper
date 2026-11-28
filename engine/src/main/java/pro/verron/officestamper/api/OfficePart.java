package pro.verron.officestamper.api;

import java.util.List;

/// A part of an [OfficeDocument] (e.g. a worksheet or the main document
/// part), exposing its content and comments without leaking the underlying
/// library types.
public interface OfficePart {

    /// Returns the part name.
    ///
    /// @return the part name
    String name();

    /// Returns a live, mutable view of the content tree of this part.
    ///
    /// @return a live, mutable view of the content tree of this part
    Content content();

    /// Returns the comments declared in this part.
    ///
    /// @return the comments declared in this part
    List<Comment> comments();

    /// Returns the document this part belongs to.
    ///
    /// @return the document this part belongs to
    OfficeDocument document();

    /// Returns the hook and comment discovery service for this part.
    ///
    /// @return the hook and comment discovery service for this part
    Hooks hooks();

    /// Returns a factory creating format-native elements bound to this document.
    ///
    /// The factory lives on the part rather than on the engine so that replacement content is
    /// always created by the same provider that owns the part being modified — resolvers and
    /// exception resolvers never build elements themselves.
    ///
    /// @return a factory creating format-native elements bound to this document
    ElementFactory factory();

    /// Returns the native representation of this part, for processors that implement
    /// format-specific actions against the provider's types (e.g. the docx4j part object).
    ///
    /// @param type the expected native type
    /// @param <T>  the native type
    /// @return the native representation, cast to the given type
    /// @throws IllegalArgumentException if the provider does not support the requested type
    <T> T unwrap(Class<T> type);
}
