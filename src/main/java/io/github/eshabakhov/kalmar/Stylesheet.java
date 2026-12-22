/*
 * XML and XSLT media support.
 */
package io.github.eshabakhov.kalmar;

import javax.xml.transform.Templates;

/**
 * Source of a trusted XSLT transformation.
 * Example: {@code new MediaXslt("catalog", new StylesheetClasspath("/books.xsl"))}.
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface Stylesheet {

    /**
     * Compile a reusable template. Each MediaXslt calls this once at creation.
     *
     * @return Compiled stylesheet
     */
    Templates compile();
}
