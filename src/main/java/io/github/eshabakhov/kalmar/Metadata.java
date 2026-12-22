/*
 * Kalmar.
 */
package io.github.eshabakhov.kalmar;

/**
 * Scalar metadata of a printed object.
 * Example: {@code media.metadata().with("id", 42).print()}.
 *
 * @param <T> Result type
 * @since 0.1.0
 */
public interface Metadata<T> extends Media<T> {

    /**
     * Print text.
     *
     * @param name Field name
     * @param value Value to publish
     * @return Updated metadata context
     */
    Metadata<T> with(String name, String value);

    /**
     * Print an integer.
     *
     * @param name Field name
     * @param value Value to publish
     * @return Updated metadata context
     */
    Metadata<T> with(String name, long value);

    /**
     * Print a floating-point number.
     *
     * @param name Field name
     * @param value Value to publish
     * @return Updated metadata context
     */
    Metadata<T> with(String name, double value);

    /**
     * Print a boolean.
     *
     * @param name Field name
     * @param value Value to publish
     * @return Updated metadata context
     */
    Metadata<T> with(String name, boolean value);
}
