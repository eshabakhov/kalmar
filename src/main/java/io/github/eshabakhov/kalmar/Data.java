/*
 * Kalmar.
 */
package io.github.eshabakhov.kalmar;

/**
 * Content of a printed object.
 * Example: {@code media.data().with("id", 42).print()}.
 *
 * @param <T> Result type
 * @since 0.1.0
 */
public interface Data<T> extends Media<T> {

    /**
     * Print text.
     *
     * @param name Field name
     * @param value Value to publish
     * @return Updated data context
     */
    Data<T> with(String name, String value);

    /**
     * Print an integer.
     *
     * @param name Field name
     * @param value Value to publish
     * @return Updated data context
     */
    Data<T> with(String name, long value);

    /**
     * Print a floating-point number.
     *
     * @param name Field name
     * @param value Value to publish
     * @return Updated data context
     */
    Data<T> with(String name, double value);

    /**
     * Print a boolean.
     *
     * @param name Field name
     * @param value Value to publish
     * @return Updated data context
     */
    Data<T> with(String name, boolean value);

    /**
     * Print a nested object in a separate scope.
     *
     * @param name Field name
     * @param value Value to publish
     * @return Updated data context
     * @throws Exception If a nested printer fails
     */
    Data<T> with(String name, Printable value) throws Exception;

    /**
     * Print a JSON array or repeated XML elements in iteration order.
     *
     * @param name Field name
     * @param value Objects to publish
     * @return Updated data context
     * @throws Exception If a nested printer fails
     */
    Data<T> with(String name, Iterable<? extends Printable> value)
        throws Exception;
}
