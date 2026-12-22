/*
 * Kalmar.
 */
package io.github.eshabakhov.kalmar;

/**
 * An object that chooses the data to publish.
 * Example: {@code book.print(new MediaXml("book")).print()}.
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface Printable {

    /**
     * Publish selected data into the supplied media.
     *
     * @param media Destination
     * @param <T> Result type
     * @return Media containing the published data
     * @throws Exception If printing fails
     */
    <T> Media<T> print(Media<T> media) throws Exception;
}
