package pro.verron.officestamper.api;

import java.util.List;

/// The live, mutable content of a container: an [OfficePart]'s body or the children of a container
/// [Element]. All splicing operations of the engine go through views of this interface.
public interface Content {

    /// Returns a snapshot of the current child elements of this content.
    ///
    /// @return a snapshot of the current child elements of this content
    List<Element> elements();

    /// Returns the index of the given element in this content.
    ///
    /// @param element the element to locate
    /// @return the index of the element in this content, or -1 if it is not present
    int indexOf(Element element);

    /// Inserts the given elements into this content at the given index. Elements produced by
    /// [Element#copy()] are detached; this operation re-parents them to the container.
    ///
    /// @param index    the position at which to insert the elements
    /// @param elements the elements to insert
    void addAll(int index, List<Element> elements);

    /// Removes the given element from this content (no-op when it is not present).
    ///
    /// @param element the element to remove
    void remove(Element element);
}
