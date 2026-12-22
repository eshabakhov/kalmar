/*
 * Tests for immutable media serialization.
 */
package io.github.eshabakhov.kalmar.media;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.github.eshabakhov.kalmar.Data;
import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.Metadata;
import io.github.eshabakhov.kalmar.Printable;
import io.github.eshabakhov.kalmar.printable.Book;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Verifies JSON media output.
 * For example, verify that empty collections retain their array shape.
 *
 * @since 0.1.0
 */
final class MediaJsonTest {

    /**
     * Empty JSON media prints an empty object.
     */
    @Test
    @DisplayName("Empty JSON media prints an empty object.")
    void empties() {
        MatcherAssert.assertThat(
            "Empty JSON media did not print an empty object",
            new MediaJson().print().toString(),
            Matchers.is("{}")
        );
    }

    /**
     * JSON media rejects a repeated metadata name.
     */
    @Test
    @DisplayName("JSON media rejects a repeated metadata name.")
    void repeats() {
        final String name = "цена%s".formatted(UUID.randomUUID());
        final Metadata<ObjectNode> metadata = new MediaJson().metadata().with(name, 7);
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> metadata.with(name, 2.5),
            "JSON media accepted a repeated metadata name"
        );
    }

    /**
     * JSON media rejects a repeated scalar data name.
     */
    @Test
    @DisplayName("JSON media rejects a repeated scalar data name.")
    void refuses() {
        final String name = "цена%s".formatted(UUID.randomUUID());
        final Data<ObjectNode> data = new MediaJson().data().with(name, 7);
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> data.with(name, 2.5),
            "JSON media accepted a repeated scalar data name"
        );
    }

    /**
     * JSON media rejects a repeated name whose value is null.
     */
    @Test
    @DisplayName("JSON media rejects a repeated name whose value is null.")
    void forbids() {
        final String name = "цена%s".formatted(UUID.randomUUID());
        final String value = Optional.<String>empty().orElse(null);
        final Data<ObjectNode> data = new MediaJson().data().with(name, value);
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> data.with(name, value),
            "JSON media accepted a repeated name with a null value"
        );
    }

    /**
     * JSON media rejects a repeated array name.
     */
    @Test
    @DisplayName("JSON media rejects a repeated array name.")
    void disallows() throws Exception {
        final String name = "книги%s".formatted(UUID.randomUUID());
        final Data<ObjectNode> data = new MediaJson().data().with(name, List.of());
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> data.with(name, List.of(new Book(7, "Сказка"))),
            "JSON media accepted a repeated array name"
        );
    }

    /**
     * JSON media renders nested records with scalar values.
     */
    @Test
    @DisplayName("JSON media renders nested records with scalar values.")
    void renders() throws Exception {
        final String title = "Книги & <script> %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "JSON media lost or altered values in a nested catalog",
            new MediaJson().metadata().with("total", 2).data().with("active", true).with(
                "books",
                new Printable() {
                    @Override
                    public <T> Media<T> print(final Media<T> media) throws Exception {
                        return media.data().with(
                            "book",
                            List.of(new Book(42, title), new Book(7, "A & B"))
                        );
                    }
                }
            ).with("next", Optional.<String>empty().orElse(null)).with("price", 2.5)
                .print().toString(),
            Matchers.is(
                """
                {"total":2,"active":true,"books":{"book":[{"id":42,"title":"%s"},\
                {"id":7,"title":"A & B"}]},"next":null,"price":2.5}""".formatted(title)
            )
        );
    }

    /**
     * JSON media preserves scalar types in reselected contexts.
     */
    @Test
    @DisplayName("JSON media preserves scalar types in reselected contexts.")
    void switches() throws Exception {
        final String title = "Книга %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "Switching JSON contexts lost a scalar or changed its type",
            new MediaJson().data().with("title", title).data().with("pages", 4_294_967_296L)
                .metadata().with("language", "русский").metadata().with("edition", 2L)
                .data().with("price", 2.5).with("available", true)
                .metadata().with("rating", 4.5).with("archived", false).print().toString(),
            Matchers.is(
                """
                {"title":"%s","pages":4294967296,"language":"русский","edition":2,\
                "price":2.5,"available":true,"rating":4.5,"archived":false}""".formatted(title)
            )
        );
    }

    /**
     * A printable book becomes a JSON object at the requested field.
     */
    @Test
    @DisplayName("A printable book becomes a JSON object at the requested field.")
    void nests() throws Exception {
        final String title = "Книга %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "JSON media failed to render a printable child as an object",
            new MediaJson().data().with("book", new Book(42, title)).print().toString(),
            Matchers.is("{\"book\":{\"id\":42,\"title\":\"%s\"}}".formatted(title))
        );
    }

    /**
     * JSON media rejects a repeated child name before printing the child.
     */
    @Test
    @DisplayName("JSON media rejects a repeated child name before printing the child.")
    void duplicates() throws Exception {
        final String name = "книга%s".formatted(UUID.randomUUID());
        final Data<ObjectNode> data = new MediaJson().data().with(name, new Book(42, "Книга"));
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> data.with(
                name,
                new Printable() {
                    @Override
                    public <T> Media<T> print(final Media<T> media) {
                        throw new AssertionError("JSON media printed the repeated child");
                    }
                }
            ),
            "JSON media accepted a repeated composite field"
        );
    }

    /**
     * JSON media retains empty arrays alongside metadata.
     */
    @Test
    @DisplayName("JSON media retains empty arrays alongside metadata.")
    void retains() throws Exception {
        final String name = "авторы%s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "JSON media omitted empty arrays or their adjacent metadata",
            new MediaJson().data().with("book", List.of()).with(name, List.of())
                .metadata().with("total", 0).print().toString(),
            Matchers.is("{\"book\":[],\"%s\":[],\"total\":0}".formatted(name))
        );
    }

    /**
     * JSON media isolates its printed trees from mutation.
     */
    @Test
    @DisplayName("JSON media isolates its printed trees from mutation.")
    void isolates() throws Exception {
        final String title = "Книги %s".formatted(UUID.randomUUID());
        final Media<ObjectNode> media = new MediaJson().data().with("book", new Book(42, title));
        media.print().removeAll();
        MatcherAssert.assertThat(
            "Mutating a printed JSON tree corrupted subsequent output",
            media.print().at("/book/title").textValue(),
            Matchers.is(title)
        );
    }

    /**
     * JSON media can branch concurrently from the same source.
     */
    @Test
    @Timeout(10)
    @DisplayName("JSON media can branch concurrently from the same source.")
    void branches() throws Exception {
        final Media<ObjectNode> media = new MediaJson().data().with(
            "book", new Book(42, "Книги %s".formatted(UUID.randomUUID()))
        );
        final FutureTask<Integer> task = new FutureTask<>(
            () -> media.data().with("total", 2).print().size()
        );
        Thread.startVirtualThread(task);
        MatcherAssert.assertThat(
            "Printing a JSON branch changed the source or lost the new field",
            List.of(media.print().size(), task.get(5, TimeUnit.SECONDS)),
            Matchers.is(List.of(1, 2))
        );
    }

    /**
     * JSON media rejects a data name already used for metadata.
     */
    @Test
    @DisplayName("JSON media rejects a data name already used for metadata.")
    void rejects() {
        final String name = "номер%s".formatted(UUID.randomUUID());
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new MediaJson().metadata().with(name, 1).data().with(name, 2),
            "JSON media accepted a data name already used for metadata"
        );
    }
}
