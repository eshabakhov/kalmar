/*
 * Kalmar.
 */
package io.github.eshabakhov.kalmar.data;

import io.github.eshabakhov.kalmar.Data;
import io.github.eshabakhov.kalmar.Metadata;
import io.github.eshabakhov.kalmar.Printable;
import io.github.eshabakhov.kalmar.media.MediaDom;
import java.util.List;

/**
 * XML data context, e.g. {@code media.data().with("id", 1)}.
 *
 * @param <T> Rendered result
 * @since 0.1.0
 */
public final class DataXml<T> implements Data<T> {

    /** Current branch. */
    private final MediaDom<T> origin;

    /**
     * Select this context.
     *
     * @param origin Current branch
     */
    public DataXml(final MediaDom<T> origin) {
        this.origin = origin;
    }

    @Override
    public Data<T> data() {
        return this;
    }

    @Override
    public Metadata<T> metadata() {
        return this.origin.metadata();
    }

    @Override
    public T print() {
        return this.origin.print();
    }

    @Override
    public Data<T> with(final String name, final String value) {
        return this.origin.element(name, value).data();
    }

    @Override
    public Data<T> with(final String name, final long value) {
        return this.with(name, String.valueOf(value));
    }

    @Override
    public Data<T> with(final String name, final double value) {
        return this.with(name, String.valueOf(value));
    }

    @Override
    public Data<T> with(final String name, final boolean value) {
        return this.with(name, String.valueOf(value));
    }

    @Override
    public Data<T> with(final String name, final Printable value) throws Exception {
        return this.with(name, List.of(value));
    }

    @Override
    public Data<T> with(final String name, final Iterable<? extends Printable> value)
        throws Exception {
        return this.origin.append(name, value).data();
    }
}
