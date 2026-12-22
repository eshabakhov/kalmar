/*
 * Kalmar.
 */
package io.github.eshabakhov.kalmar.metadata;

import io.github.eshabakhov.kalmar.Data;
import io.github.eshabakhov.kalmar.Metadata;
import io.github.eshabakhov.kalmar.media.MediaDom;

/**
 * XML metadata context, e.g. {@code media.metadata().with("id", 1)}.
 *
 * @param <T> Rendered result
 * @since 0.1.0
 */
public final class MetadataXml<T> implements Metadata<T> {

    /** Current branch. */
    private final MediaDom<T> origin;

    /**
     * Select this context.
     *
     * @param origin Current branch
     */
    public MetadataXml(final MediaDom<T> origin) {
        this.origin = origin;
    }

    @Override
    public Data<T> data() {
        return this.origin.data();
    }

    @Override
    public Metadata<T> metadata() {
        return this;
    }

    @Override
    public T print() {
        return this.origin.print();
    }

    @Override
    public Metadata<T> with(final String name, final String value) {
        return this.origin.attribute(name, value).metadata();
    }

    @Override
    public Metadata<T> with(final String name, final long value) {
        return this.with(name, String.valueOf(value));
    }

    @Override
    public Metadata<T> with(final String name, final double value) {
        return this.with(name, String.valueOf(value));
    }

    @Override
    public Metadata<T> with(final String name, final boolean value) {
        return this.with(name, String.valueOf(value));
    }
}
