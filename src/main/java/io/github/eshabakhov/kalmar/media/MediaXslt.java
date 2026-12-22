/*
 * XML and XSLT media support.
 */
package io.github.eshabakhov.kalmar.media;

import io.github.eshabakhov.kalmar.Data;
import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.Metadata;
import io.github.eshabakhov.kalmar.Stylesheet;
import io.github.eshabakhov.kalmar.stylesheet.StylesheetClasspath;
import io.github.eshabakhov.kalmar.stylesheet.StylesheetText;
import java.util.Map;
import javax.xml.transform.Templates;
import javax.xml.transform.Transformer;

/**
 * Reusable XSLT 1.0 target.
 * Supply trusted stylesheets, e.g. {@code new MediaXslt("book", new StylesheetText(xsl))}.
 *
 * @since 0.1.0
 */
public final class MediaXslt implements Media<String> {

    /**
     * XML document with its rendering strategy.
     */
    private final Media<String> origin;

    /**
     * Compile an inline stylesheet without parameters.
     *
     * @param root Element name
     * @param stylesheet Trusted XSLT source
     */
    public MediaXslt(final String root, final String stylesheet) {
        this(root, stylesheet, Map.of());
    }

    /**
     * Compile an inline stylesheet with parameters.
     *
     * @param root Element name
     * @param stylesheet Trusted XSLT source
     * @param params Stylesheet parameters
     */
    public MediaXslt(final String root, final String stylesheet, final Map<String, String> params) {
        this(root, new StylesheetText(stylesheet), params);
    }

    /**
     * Load the stylesheet and sibling imports relative to the anchor class.
     *
     * @param root Element name
     * @param anchor Class used to locate the resource
     * @param path Stylesheet resource name
     * @param params Stylesheet parameters
     */
    // @checkstyle ParameterNumberCheck (1 line)
    public MediaXslt(
        final String root, final Class<?> anchor, final String path,
        final Map<String, String> params
    ) {
        this(root, new StylesheetClasspath(anchor, path), params);
    }

    /**
     * Compile a stylesheet without parameters.
     *
     * @param root Element name
     * @param stylesheet Trusted transformation
     */
    public MediaXslt(final String root, final Stylesheet stylesheet) {
        this(root, stylesheet, Map.of());
    }

    /**
     * Compile once and retain an immutable snapshot of the parameters.
     *
     * @param root Element name
     * @param stylesheet Trusted transformation
     * @param params Stylesheet parameters
     */
    public MediaXslt(
        final String root, final Stylesheet stylesheet, final Map<String, String> params
    ) {
        this(root, stylesheet.compile(), Map.copyOf(params));
    }

    private MediaXslt(
        final String root, final Templates templates, final Map<String, String> params
    ) {
        this.origin = new MediaXml(
            root,
            () -> {
                final Transformer transformer = templates.newTransformer();
                params.forEach(transformer::setParameter);
                return transformer;
            }
        );
    }

    @Override
    public Data<String> data() {
        return this.origin.data();
    }

    @Override
    public Metadata<String> metadata() {
        return this.origin.metadata();
    }

    @Override
    public String print() {
        return this.origin.print();
    }
}
