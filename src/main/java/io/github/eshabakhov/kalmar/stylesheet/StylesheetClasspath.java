/*
 * XML and XSLT media support.
 */
package io.github.eshabakhov.kalmar.stylesheet;

import io.github.eshabakhov.kalmar.Stylesheet;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.Function;
import javax.xml.transform.Templates;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamSource;

/**
 * Classpath stylesheet with sibling imports and includes.
 * Example: {@code new StylesheetClasspath("/xslt/page.xsl")}.
 *
 * @since 0.1.0
 */
public final class StylesheetClasspath implements Stylesheet {

    /** Resource lookup shared by the root and its dependencies. */
    private final Function<String, InputStream> loader;

    /** Root resource path. */
    private final String path;

    /**
     * Locate a resource using the library's class loader.
     *
     * @param path Resource name starting with a slash for a classpath root lookup
     */
    public StylesheetClasspath(final String path) {
        this(Stylesheet.class, path);
    }

    /**
     * Locate a resource relative to an application class.
     *
     * @param anchor Class used to locate the resource
     * @param path Absolute path or name relative to the anchor package
     */
    public StylesheetClasspath(final Class<?> anchor, final String path) {
        this(anchor::getResourceAsStream, path);
    }

    /**
     * Select a resource lookup for the stylesheet and its dependencies.
     *
     * @param loader Resource lookup
     * @param path Root stylesheet path
     */
    StylesheetClasspath(final Function<String, InputStream> loader, final String path) {
        this.loader = loader;
        this.path = path;
    }

    @Override
    public Templates compile() {
        try {
            final TransformerFactory factory = StylesheetText.factory();
            factory.setURIResolver(this::resolve);
            return factory.newTemplates(this.resource(this.path));
        } catch (final TransformerConfigurationException err) {
            throw new IllegalArgumentException(
                String.format("Invalid XSLT stylesheet %s", this.path), err
            );
        }
    }

    private StreamSource resolve(final String href, final String base) throws TransformerException {
        if (!href.matches("[a-zA-Z0-9_.-]+[.]xslt?")) {
            throw new TransformerException(
                String.format("Invalid stylesheet reference %s in %s", href, base)
            );
        }
        return this.resource(this.path.substring(0, this.path.lastIndexOf('/') + 1) + href);
    }

    private StreamSource resource(final String name) {
        try (InputStream input = this.loader.apply(name)) {
            if (input == null) {
                throw new IllegalArgumentException(String.format("Missing stylesheet %s", name));
            }
            return new StreamSource(
                new ByteArrayInputStream(input.readAllBytes()), String.format("classpath:%s", name)
            );
        } catch (final IOException err) {
            throw new IllegalArgumentException(
                String.format("Cannot read stylesheet %s", name), err
            );
        }
    }
}
