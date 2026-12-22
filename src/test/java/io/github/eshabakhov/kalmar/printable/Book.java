/*
 * Printable fixtures for media serialization tests.
 */
package io.github.eshabakhov.kalmar.printable;

import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.Printable;

/**
 * Supplies a printable book for serializer tests.
 * For example, print a book with an ID of 42 and a title of "Книги".
 *
 * @param id Book identifier
 * @param title Book title
 * @since 0.1.0
 */
public record Book(long id, String title) implements Printable {

    @Override
    public <T> Media<T> print(final Media<T> media) {
        return media.metadata().with("id", this.id).data().with("title", this.title);
    }
}
