/*
 * Tests for stylesheet resources.
 */
package io.github.eshabakhov.kalmar.stylesheet;

import java.io.IOException;
import java.io.PipedInputStream;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Checks resource boundaries, including imports outside the stylesheet directory.
 * For example, compile a resource that imports a stylesheet from its parent directory.
 *
 * @since 0.1.0
 */
final class StylesheetClasspathTest {

    /**
     * An absent stylesheet fails before rendering.
     */
    @Test
    @DisplayName("Compilation rejects missing classpath resources.")
    void rejects() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new StylesheetClasspath(
                "/книга-%s.xsl".formatted(UUID.randomUUID())
            ).compile(),
            "Compilation accepted a missing stylesheet"
        );
    }

    /**
     * Capture a resource read failure.
     */
    @Test
    @DisplayName("Compilation reports an unreadable stylesheet.")
    void reports() throws IOException {
        try (PipedInputStream pipe = new PipedInputStream()) {
            Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> new StylesheetClasspath(
                    name -> pipe, "/книга-%s.xsl".formatted(UUID.randomUUID())
                ).compile(),
                "Compilation ignored a failed stylesheet read"
            );
        }
    }

    /**
     * Reject imports outside the selected directory.
     */
    @Test
    @DisplayName("A stylesheet cannot import resources from its parent directory.")
    void restricts() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new StylesheetClasspath(
                StylesheetClasspathTest.class, "/restricted/invalid-import.xsl"
            ).compile(),
            "Compilation allowed an import outside the resource directory"
        );
    }
}
