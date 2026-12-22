/*
 * XML and XSLT media support.
 */
package io.github.eshabakhov.kalmar.stylesheet;

import io.github.eshabakhov.kalmar.Stylesheet;
import java.io.StringReader;
import javax.xml.XMLConstants;
import javax.xml.transform.Templates;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamSource;

/**
 * Self-contained XSLT source, e.g. {@code new StylesheetText(source).compile()}.
 *
 * @since 0.1.0
 */
public final class StylesheetText implements Stylesheet {

    /** Trusted XSLT source. */
    private final String source;

    /**
     * Store the stylesheet text.
     *
     * @param source XSLT source
     */
    public StylesheetText(final String source) {
        this.source = source;
    }

    @Override
    public Templates compile() {
        try (StringReader reader = new StringReader(this.source)) {
            return StylesheetText.factory().newTemplates(new StreamSource(reader));
        } catch (final TransformerConfigurationException err) {
            throw new IllegalArgumentException("Invalid XSLT stylesheet", err);
        }
    }

    /**
     * Create an isolated factory for the built-in stylesheet sources.
     *
     * @return Configured JDK transformer factory
     * @throws TransformerConfigurationException If secure processing cannot be enabled
     */
    static TransformerFactory factory() throws TransformerConfigurationException {
        final TransformerFactory factory = TransformerFactory.newDefaultInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
        return factory;
    }
}
