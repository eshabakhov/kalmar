/*
 * Tests for immutable media serialization.
 */
package io.github.eshabakhov.kalmar.media;

import io.github.eshabakhov.kalmar.Data;
import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.Printable;
import io.github.eshabakhov.kalmar.printable.Book;
import java.io.StringReader;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

/**
 * Verifies XML media serialization.
 * For example, verify that element and attribute whitespace survives parsing.
 *
 * @since 0.1.0
 */
final class MediaXmlTest {

    /**
     * An HTML root must still follow XML serialization rules.
     */
    @Test
    @DisplayName("An HTML root preserves XML escaping and empty elements.")
    void serializes() {
        final String text = "текст%s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "The HTML root switched the serializer to HTML mode",
            new MediaXml("html").data().with("br", "").with("script", "<%s>".formatted(text))
                .print(),
            Matchers.is("<html><br/><script>&lt;%s&gt;</script></html>".formatted(text))
        );
    }

    /**
     * Empty XML media prints only the named root.
     */
    @Test
    @DisplayName("Empty XML media prints only the named root.")
    void empties() throws Exception {
        final String name = "каталог%s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "Empty XML media failed to print only the named root",
            new MediaXml(name).print(),
            Matchers.is("<%s/>".formatted(name))
        );
    }

    /**
     * Attribute names are unique within one element.
     */
    @Test
    @DisplayName("XML media rejects a repeated attribute.")
    void attributes() {
        final String name = "активен%s".formatted(UUID.randomUUID());
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new MediaXml("каталог").metadata().with(name, true).with(name, false),
            "XML media overwrote an attribute"
        );
    }

    /**
     * The same element cannot be written in separate calls.
     */
    @Test
    @DisplayName("XML media rejects a repeated scalar child after a sibling.")
    void scalars() {
        final String name = "цена%s".formatted(UUID.randomUUID());
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new MediaXml("каталог").data().with("валюта", "₽").with(name, 7).with(name, 2.5),
            "XML media overwrote a scalar element"
        );
    }

    /**
     * XML media preserves scalar values in reselected contexts.
     */
    @Test
    @DisplayName("XML media preserves scalar values in reselected contexts.")
    void switches() throws Exception {
        final String title = "Книга %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "Switching XML contexts lost an element or attribute",
            new MediaXml("каталог").data().with("title", title)
                .data().with("pages", 4_294_967_296L)
                .metadata().with("language", "русский").metadata().with("edition", 2L)
                .data().with("price", 2.5).with("available", true)
                .metadata().with("rating", 4.5).with("archived", false).print(),
            Matchers.is(
                """
                <каталог archived="false" edition="2" language="русский" rating="4.5">\
                <title>%s</title><pages>4294967296</pages><price>2.5</price>\
                <available>true</available></каталог>""".formatted(title)
            )
        );
    }

    /**
     * Null metadata is printed as an empty attribute.
     */
    @Test
    @DisplayName("XML media emits an empty attribute for null text.")
    void clears() {
        final String name = "имя%s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "XML media lost an empty attribute",
            new MediaXml("каталог").metadata().with(name, Optional.<String>empty().orElse(null))
                .print(),
            Matchers.is("<каталог %s=\"\"/>".formatted(name))
        );
    }

    /**
     * A printable book writes directly to XML media.
     */
    @Test
    @DisplayName("A printable book writes directly to XML media.")
    void formats() throws Exception {
        final String title = "Книга %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "The printable book failed to write its fields to XML media",
            new Book(42, title).print(new MediaXml("book")).print(),
            Matchers.is("<book id=\"42\"><title>%s</title></book>".formatted(title))
        );
    }

    /**
     * XML media rejects a second child with the same name.
     */
    @Test
    @DisplayName("XML media rejects a second child with the same name.")
    void duplicates() throws Exception {
        final String name = "книга%s".formatted(UUID.randomUUID());
        final Data<String> data = new MediaXml("каталог").data().with(
            name, new Book(42, "Книга")
        );
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> data.with(name, new Book(7, "Сказка")),
            "XML media accepted a repeated composite field"
        );
    }

    /**
     * XML media escapes text in nested elements.
     */
    @Test
    @DisplayName("XML media escapes text in nested elements.")
    void escapes() throws Exception {
        final String title = "Книги %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "XML media failed to escape text in a nested element",
            new MediaXml("page").data().with(
                "books",
                new Printable() {
                    @Override
                    public <T> Media<T> print(final Media<T> media) throws Exception {
                        return media.data().with(
                            "book",
                            List.of(new Book(42, "%s &".formatted(title)), new Book(7, "<script>"))
                        );
                    }
                }
            ).print(),
            Matchers.is(
                """
                <page><books><book id="42"><title>%s &amp;</title></book>\
                <book id="7"><title>&lt;script&gt;</title></book></books></page>""".formatted(title)
            )
        );
    }

    /**
     * XML media preserves whitespace in attribute values.
     */
    @Test
    @DisplayName("XML media preserves whitespace in attribute values.")
    void preserves() throws Exception {
        final String value = "\t%n%c\"'<&>📚%s".formatted(13, UUID.randomUUID());
        MatcherAssert.assertThat(
            "XML media changed whitespace in an attribute",
            this.parse(new MediaXml("html").metadata().with("label", value).print())
                .getAttribute("label"),
            Matchers.is(value)
        );
    }

    /**
     * XML media preserves whitespace in element text.
     */
    @Test
    @DisplayName("XML media preserves whitespace in element text.")
    void roundtrips() throws Exception {
        final String value = "\t%n%c\"'<&>📚%s".formatted(13, UUID.randomUUID());
        MatcherAssert.assertThat(
            "XML media changed whitespace in text",
            this.parse(new MediaXml("html").data().with("text", value).print()).getTextContent(),
            Matchers.is(value)
        );
    }

    /**
     * XML media marks missing elements with xsi:nil.
     */
    @Test
    @DisplayName("XML media marks missing elements with xsi:nil.")
    void marks() throws Exception {
        MatcherAssert.assertThat(
            "XML media omitted the xsi:nil marker",
            this.parse(
                new MediaXml("html").data().with(
                    "нет%s".formatted(UUID.randomUUID()), Optional.<String>empty().orElse(null)
                ).print()
            ).getLastChild().getAttributes()
                .getNamedItemNS(XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, "nil").getNodeValue(),
            Matchers.is("true")
        );
    }

    /**
     * XML media rejects an invalid root name.
     *
     * @param name Invalid XML name
     */
    @ParameterizedTest
    @ValueSource(strings = {"a b", "a:b", "a/>", "1a", ""})
    @DisplayName("XML media rejects an invalid root name.")
    void validates(final String name) throws Exception {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new MediaXml(name).print(),
            "XML media accepted an invalid root name"
        );
    }

    /**
     * XML media rejects an invalid attribute name.
     *
     * @param name Invalid XML name
     */
    @ParameterizedTest
    @ValueSource(strings = {"a b", "a:b", "a/>", "1a", ""})
    @DisplayName("XML media rejects an invalid attribute name.")
    void checks(final String name) throws Exception {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new MediaXml("узел").metadata().with(name, 1).print(),
            "XML media accepted an invalid attribute name"
        );
    }

    /**
     * XML media rejects an invalid element name.
     *
     * @param name Invalid XML name
     */
    @ParameterizedTest
    @ValueSource(strings = {"a b", "a:b", "a/>", "1a", ""})
    @DisplayName("XML media rejects an invalid element name.")
    void guards(final String name) throws Exception {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new MediaXml("узел").data().with(name, 1).print(),
            "XML media accepted an invalid element name"
        );
    }

    /**
     * XML media rejects prohibited text characters.
     */
    @Test
    @DisplayName("XML media rejects prohibited text characters.")
    void rejects() throws Exception {
        final String value = "Книги%s\0".formatted(UUID.randomUUID());
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new MediaXml("узел").data().with("v", value).print(),
            "XML media accepted a prohibited NUL character"
        );
    }

    /**
     * Elements and attributes have independent names.
     */
    @Test
    @DisplayName("An XML attribute can share a name with a direct child.")
    void shares() {
        final String name = "номер%s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "XML media lost a child or its namesake attribute",
            new MediaXml("узел").data().with(name, 2).metadata().with(name, 1).print(),
            Matchers.is("<узел %s=\"1\"><%s>2</%s></узел>".formatted(name, name, name))
        );
    }

    /**
     * A collection may reuse an attribute name.
     */
    @Test
    @DisplayName("A single collection can print siblings named after an attribute.")
    void groups() throws Exception {
        final String name = "книга%s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "XML media dropped siblings whose name matched an attribute",
            this.parse(
                new MediaXml("каталог").metadata().with(name, 2).data()
                    .with(name, List.of(new Book(1, "А"), new Book(2, "Б"))).print()
            ).getElementsByTagName(name).getLength(),
            Matchers.is(2)
        );
    }

    /**
     * A second collection cannot extend a previously printed sequence.
     */
    @Test
    @DisplayName("XML media rejects a second collection with the same name.")
    void collections() throws Exception {
        final String name = "книга%s".formatted(UUID.randomUUID());
        final Data<String> catalog = new MediaXml("каталог").data()
            .with(name, List.of(new Book(1, "А")));
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> catalog.with(name, List.of(new Book(2, "Б"))),
            "XML media accepted a second collection with the same name"
        );
    }

    /**
     * Named arrays repeat the requested XML item directly.
     */
    @Test
    @DisplayName("XML media prints named array items without an extra wrapper.")
    void repeats() throws Exception {
        final String title = "Книга %s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "XML media added an unexpected collection wrapper",
            new MediaXml("page").data().with("book", List.of(new Book(42, title))).print(),
            Matchers.is("<page><book id=\"42\"><title>%s</title></book></page>".formatted(title))
        );
    }

    /**
     * XML media omits elements for empty collections.
     */
    @Test
    @DisplayName("XML media omits elements for empty collections.")
    void omits() throws Exception {
        MatcherAssert.assertThat(
            "XML media emitted an element for an empty collection or lost the price",
            new MediaXml("page").data().with("книги%s".formatted(UUID.randomUUID()), List.of())
                .metadata().with("price", 2.5).print(),
            Matchers.is("<page price=\"2.5\"/>")
        );
    }

    /**
     * An empty collection contributes no child names.
     */
    @Test
    @DisplayName("An empty XML collection leaves its name available.")
    void reuses() throws Exception {
        final String name = "книга%s".formatted(UUID.randomUUID());
        MatcherAssert.assertThat(
            "An empty XML collection reserved its element name",
            new MediaXml("root").data().with(name, List.of()).with(name, 42).print(),
            Matchers.is("<root><%s>42</%s></root>".formatted(name, name))
        );
    }

    /**
     * Name checks only inspect siblings.
     */
    @Test
    @DisplayName("The catalog and its book can each have a title without changing the source.")
    void branches() throws Exception {
        final String title = "Книга %s".formatted(UUID.randomUUID());
        final Data<String> catalog = new MediaXml("catalog").data()
            .with("book", new Book(42, title));
        MatcherAssert.assertThat(
            "Adding a catalog title changed the book title or the source",
            List.of(catalog.with("title", "Второй").print(), catalog.print()),
            Matchers.contains(
                "<catalog><book id=\"42\"><title>%s</title></book><title>Второй</title></catalog>"
                    .formatted(title),
                "<catalog><book id=\"42\"><title>%s</title></book></catalog>".formatted(title)
            )
        );
    }

    /*
     * Parses rendered XML and returns its root element.
     */
    private Element parse(final String xml) throws Exception {
        try (StringReader input = new StringReader(xml)) {
            return DocumentBuilderFactory.newDefaultNSInstance().newDocumentBuilder()
                .parse(new InputSource(input)).getDocumentElement();
        }
    }
}
