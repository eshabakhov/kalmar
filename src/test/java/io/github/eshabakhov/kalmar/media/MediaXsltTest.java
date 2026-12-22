/*
 * Tests for immutable media serialization.
 */
package io.github.eshabakhov.kalmar.media;

import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.printable.Book;
import io.github.eshabakhov.kalmar.stylesheet.StylesheetClasspath;
import io.github.eshabakhov.kalmar.stylesheet.StylesheetText;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifies XSLT transformation and resource resolution.
 * For example, verify that the stylesheet can render a supplied heading.
 *
 * @since 0.1.0
 */
final class MediaXsltTest {

    /**
     * XSLT media renders HTML using a supplied parameter.
     */
    @Test
    @DisplayName("XSLT media renders HTML using a supplied parameter.")
    void renders() throws Exception {
        final String heading = "Читать %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "XSLT media lost the supplied heading or serialized the book incorrectly",
            new Book(42, "A & B").print(
                new MediaXslt(
                    "catalog",
                    String.join(
                        "",
                        "<xsl:stylesheet version='1.0'",
                        " xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>",
                        "<xsl:output method='html' indent='no'/>",
                        "<xsl:param name='heading'/>",
                        "<xsl:template match='/catalog'>",
                        "<section><h1><xsl:value-of select='$heading'/></h1>",
                        "<p id='{@id}'><xsl:value-of select='title'/></p></section>",
                        "</xsl:template></xsl:stylesheet>"
                    ),
                    Map.of("heading", heading)
                )
            ).print(),
            Matchers.is(
                "<section><h1>%s</h1><p id=\"42\">A &amp; B</p></section>".formatted(heading)
            )
        );
    }

    /**
     * XSLT media resolves sibling stylesheet imports.
     */
    @Test
    @DisplayName("XSLT media resolves sibling stylesheet imports.")
    void imports() throws Exception {
        final String heading = "Книги %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "XSLT media failed to render a template from a sibling stylesheet",
            new Book(42, "<script>").print(
                new MediaXslt(
                    "catalog", MediaXsltTest.class, "/library.xsl", Map.of("heading", heading)
                )
            ).print(),
            Matchers.containsString("<h1>%s</h1>".formatted(heading))
        );
    }

    /**
     * An explicit stylesheet accepts supplied parameters.
     */
    @Test
    @DisplayName("An explicit classpath stylesheet uses the supplied heading.")
    void parameterizes() {
        final String heading = "Библиотека %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "The classpath stylesheet lost the supplied heading",
            new MediaXslt(
                "catalog", new StylesheetClasspath("/library.xsl"), Map.of("heading", heading)
            ).print(),
            Matchers.containsString("<h1>%s</h1>".formatted(heading))
        );
    }

    /**
     * Repeated prints share a single compilation of a custom stylesheet.
     */
    @Test
    @DisplayName("Repeated prints reuse a custom stylesheet compilation.")
    void reuses() {
        final String root = "книга%s".formatted(UUID.randomUUID());
        final AtomicInteger count = new AtomicInteger();
        final Media<String> media = new MediaXslt(
            root,
            () -> {
                count.incrementAndGet();
                return new StylesheetText(
                    String.join(
                        "",
                        "<xsl:stylesheet version='1.0'",
                        " xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>",
                        "<xsl:output method='text'/>",
                        "<xsl:template match='/'><xsl:value-of select='name(/*)'/>",
                        "</xsl:template></xsl:stylesheet>"
                    )
                ).compile();
            }
        );
        MatcherAssert.assertThat(
            "Repeated prints changed the root name or compiled the stylesheet more than once",
            List.of(media.print(), media.print(), count.get()),
            Matchers.is(List.of(root, root, 1))
        );
    }

    /**
     * XSLT media rejects includes outside supplied resources.
     */
    @Test
    @DisplayName("XSLT media rejects includes outside supplied resources.")
    void blocks() throws Exception {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new MediaXslt(
                "узел",
                String.join(
                    "",
                    "<xsl:stylesheet version='1.0'",
                    " xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>",
                    "<xsl:include href='file:///external-%s.xsl'/>".formatted(UUID.randomUUID()),
                    "</xsl:stylesheet>"
                ),
                Map.of()
            ).print(),
            "XSLT media accepted an external stylesheet include"
        );
    }

    /**
     * Render an empty root without parameters.
     */
    @Test
    @DisplayName("An inline stylesheet can read the name of an empty root.")
    void names() {
        final String root = "книга%s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "The stylesheet lost the empty root name",
            new MediaXslt(
                root,
                String.join(
                    "",
                    "<xsl:stylesheet version='1.0'",
                    " xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>",
                    "<xsl:output method='text'/>",
                    "<xsl:template match='/'><xsl:value-of select='name(/*)'/>",
                    "</xsl:template></xsl:stylesheet>"
                )
            ).print(),
            Matchers.equalTo(root)
        );
    }

    /**
     * A stylesheet receives data from the selected context.
     */
    @Test
    @DisplayName("The catalog template renders each title as escaped text.")
    void escapes() throws Exception {
        final String title = "Книга %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "The template lost or misquoted the book title",
            new MediaXslt("catalog", MediaXsltTest.class, "/books.xsl", Map.of())
                .data().with("book", new Book(42, "<%s>".formatted(title))).print(),
            Matchers.containsString("&lt;%s&gt;".formatted(title))
        );
    }

    /**
     * Terminating stylesheets must not return partial results.
     */
    @Test
    @DisplayName("A terminating stylesheet interrupts rendering.")
    void terminates() {
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> new MediaXslt(
                "книга%s".formatted(UUID.randomUUID()),
                String.join(
                    "",
                    "<xsl:stylesheet version='1.0'",
                    " xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>",
                    "<xsl:template match='/'><xsl:message terminate='yes'/>",
                    "</xsl:template></xsl:stylesheet>"
                )
            ).print(),
            "The transformation ignored a termination request"
        );
    }
}
