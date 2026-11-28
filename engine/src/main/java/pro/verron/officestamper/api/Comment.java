package pro.verron.officestamper.api;

/// A comment anchored in a document part.
public interface Comment {

    /// Returns the comment identifier.
    ///
    /// @return the comment identifier
    String id();

    /// Returns the author of the comment.
    ///
    /// @return the author of the comment
    String author();

    /// Returns the textual content of the comment.
    ///
    /// @return the textual content of the comment
    String text();
}
