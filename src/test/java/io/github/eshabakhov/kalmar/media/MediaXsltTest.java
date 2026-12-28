/*
 * Tests for immutable media serialization.
 */
package io.github.eshabakhov.kalmar.media;

import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.printable.Book;
import io.github.eshabakhov.kalmar.stylesheet.StylesheetClasspath;
import io.github.eshabakhov.kalmar.stylesheet.StylesheetText;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Verifies XSLT transformation and resource resolution.
 * For example, verify that the stylesheet can render a supplied heading.
 *
 * @since 0.1.0
 */
final class MediaXsltTest {

    /**
     * XSLT media renders HTML using XML metadata.
     */
    @Test
    @DisplayName("XSLT media renders HTML using XML metadata.")
    void renders() throws Exception {
        final String heading = "Читать %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "XSLT media lost the supplied heading or serialized the book incorrectly",
            new Book(42, "A & B").print(
                new MediaXslt(
                    new MediaXml("catalog"),
                    new StylesheetText(
                        String.join(
                            "",
                            "<xsl:stylesheet version='1.0'",
                            " xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>",
                            "<xsl:output method='html' indent='no'/>",
                            "<xsl:template match='/catalog'>",
                            "<section><h1><xsl:value-of select='@heading'/></h1>",
                            "<p id='{@id}'><xsl:value-of select='title'/></p></section>",
                            "</xsl:template></xsl:stylesheet>"
                        )
                    )
                ).metadata().with("heading", heading)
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
                    new MediaXml("catalog"),
                    new StylesheetClasspath(MediaXsltTest.class, "/library.xsl")
                ).metadata().with("heading", heading)
            ).print(),
            Matchers.containsString("<h1>%s</h1>".formatted(heading))
        );
    }

    /**
     * Each branch reads its own heading from the XML document.
     */
    @Test
    @Timeout(10)
    @DisplayName("A shared XSLT target keeps catalog headings independent.")
    void separates() throws Exception {
        final MediaXml xml = new MediaXml("catalog");
        final MediaXslt page = new MediaXslt(xml, new StylesheetClasspath("/books.xsl"));
        final String title = UUID.randomUUID().toString();
        final FutureTask<String> task = new FutureTask<>(
            () -> page.metadata().with("heading", title).print()
        );
        Thread.startVirtualThread(task);
        MatcherAssert.assertThat(
            "Rendering one catalog changed another branch or the original XML",
            List.of(
                page.metadata().with("heading", "Books").print(),
                task.get(5, TimeUnit.SECONDS),
                xml.print()
            ),
            Matchers.is(
                List.of(
                    "<section><h1>Books</h1></section>",
                    "<section><h1>%s</h1></section>".formatted(title),
                    "<catalog/>"
                )
            )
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
            new MediaXml(root),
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
                new MediaXml("узел"),
                new StylesheetText(
                    String.join(
                        "",
                        "<xsl:stylesheet version='1.0'",
                        " xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>",
                        "<xsl:include href='file:///external-%s.xsl'/>".formatted(UUID.randomUUID()),
                        "</xsl:stylesheet>"
                    )
                )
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
                new MediaXml(root),
                new StylesheetText(
                    String.join(
                        "",
                        "<xsl:stylesheet version='1.0'",
                        " xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>",
                        "<xsl:output method='text'/>",
                        "<xsl:template match='/'><xsl:value-of select='name(/*)'/>",
                        "</xsl:template></xsl:stylesheet>"
                    )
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
            new MediaXslt(
                new MediaXml("catalog"), new StylesheetClasspath("/books.xsl")
            ).data().with("book", new Book(42, "<%s>".formatted(title))).print(),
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
                new MediaXml("книга%s".formatted(UUID.randomUUID())),
                new StylesheetText(
                    String.join(
                        "",
                        "<xsl:stylesheet version='1.0'",
                        " xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>",
                        "<xsl:template match='/'><xsl:message terminate='yes'/>",
                        "</xsl:template></xsl:stylesheet>"
                    )
                )
            ).print(),
            "The transformation ignored a termination request"
        );
    }
}
