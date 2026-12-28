/*
 * XML and XSLT media support.
 */
package io.github.eshabakhov.kalmar.media;

import io.github.eshabakhov.kalmar.Data;
import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.Metadata;
import java.io.StringWriter;
import java.util.function.Function;
import javax.xml.XMLConstants;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Templates;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;

/**
 * XML 1.0 output with unqualified names. Example: {@code new MediaXml("book").print()}.
 *
 * @since 0.1.0
 */
public final class MediaXml implements Media<String> {

    /** XML tree and its serialization strategy. */
    private final MediaDom<String> origin;

    /**
     * Print XML without a declaration.
     *
     * @param root Element name
     */
    public MediaXml(final String root) {
        this(new MediaDom<>(root, MediaXml.render(MediaXml::create)));
    }

    private MediaXml(final MediaDom<String> origin) {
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

    /**
     * Apply a compiled stylesheet directly to XML snapshots.
     *
     * @param templates Compiled stylesheet
     * @return Target creating a fresh transformer for each print
     */
    Media<String> transform(final Templates templates) {
        return this.origin.branch(MediaXml.render(templates::newTransformer));
    }

    private static Transformer create() throws TransformerConfigurationException {
        final TransformerFactory factory = TransformerFactory.newDefaultInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
        final Transformer transformer = factory.newTransformer();
        transformer.setOutputProperty(OutputKeys.METHOD, "xml");
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
        return transformer;
    }

    private static Function<Document, String> render(final Transformation transformation) {
        return document -> {
            final StringWriter writer = new StringWriter();
            try {
                transformation.create().transform(
                    new DOMSource(document), new StreamResult(writer)
                );
            } catch (final TransformerException err) {
                throw new IllegalStateException("Cannot render XML document", err);
            }
            return writer.toString();
        };
    }

    /**
     * Per-render transformation, e.g. {@code templates::newTransformer}.
     *
     * @since 0.1.0
     */
    @FunctionalInterface
    private interface Transformation {

        /**
         * Prepare an independent transformation.
         *
         * @return Configured transformer
         * @throws TransformerConfigurationException If initialization fails
         */
        Transformer create() throws TransformerConfigurationException;
    }
}
