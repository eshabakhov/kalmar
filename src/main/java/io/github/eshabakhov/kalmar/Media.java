/*
 * Kalmar.
 */
package io.github.eshabakhov.kalmar;

/**
 * An immutable print target, e.g. {@code new MediaXml("book")}.
 * Switching contexts preserves every field printed so far.
 *
 * @param <T> Result type
 * @since 0.1.0
 */
public interface Media<T> {

    /**
     * Print content in the current scope.
     *
     * @return Data context
     */
    Data<T> data();

    /**
     * Print scalar metadata in the current scope.
     *
     * @return Metadata context
     */
    Metadata<T> metadata();

    /**
     * Render the current snapshot.
     *
     * @return Formatted output
     */
    T print();
}
