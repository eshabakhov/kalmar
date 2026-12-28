/*
 * XML and XSLT media support.
 */
package io.github.eshabakhov.kalmar.media;

import io.github.eshabakhov.kalmar.Data;
import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.Metadata;
import io.github.eshabakhov.kalmar.Stylesheet;

/**
 * Render XML with a trusted XSLT 1.0 stylesheet.
 * Example: {@code new MediaXslt(new MediaXml("book"), new StylesheetText(xsl))}.
 *
 * @since 0.1.0
 */
public final class MediaXslt implements Media<String> {

    /** XML target with a compiled stylesheet shared by its branches. */
    private final Media<String> origin;

    /**
     * Compile the stylesheet once and read all input from the XML tree.
     *
     * @param xml Source XML target
     * @param stylesheet Trusted transformation
     * @since 0.2.0
     */
    public MediaXslt(final MediaXml xml, final Stylesheet stylesheet) {
        this(xml.transform(stylesheet.compile()));
    }

    private MediaXslt(final Media<String> origin) {
        this.origin = origin;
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
