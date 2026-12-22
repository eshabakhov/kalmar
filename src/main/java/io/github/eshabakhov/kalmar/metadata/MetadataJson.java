/*
 * Kalmar.
 */
package io.github.eshabakhov.kalmar.metadata;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.github.eshabakhov.kalmar.Data;
import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.Metadata;
import java.util.function.Function;

/**
 * JSON metadata context, e.g. {@code media.metadata().with("id", 1)}.
 *
 * @since 0.1.0
 */
public final class MetadataJson implements Metadata<ObjectNode> {

    /** Current branch. */
    private final Media<ObjectNode> origin;

    /** Copy the root after checking the new property name. */
    private final Function<String, ObjectNode> copy;

    /** Wrap an owned root in an immutable branch. */
    private final Function<ObjectNode, Media<ObjectNode>> branch;

    /**
     * Select this context.
     *
     * @param origin Current branch
     * @param copy Root copy for a new property
     * @param branch Factory for the updated media
     */
    public MetadataJson(
        final Media<ObjectNode> origin, final Function<String, ObjectNode> copy,
        final Function<ObjectNode, Media<ObjectNode>> branch
    ) {
        this.origin = origin;
        this.copy = copy;
        this.branch = branch;
    }

    @Override
    public Data<ObjectNode> data() {
        return this.origin.data();
    }

    @Override
    public Metadata<ObjectNode> metadata() {
        return this;
    }

    @Override
    public ObjectNode print() {
        return this.origin.print();
    }

    @Override
    public Metadata<ObjectNode> with(final String name, final String value) {
        return this.branch.apply(this.copy.apply(name).put(name, value)).metadata();
    }

    @Override
    public Metadata<ObjectNode> with(final String name, final long value) {
        return this.branch.apply(this.copy.apply(name).put(name, value)).metadata();
    }

    @Override
    public Metadata<ObjectNode> with(final String name, final double value) {
        return this.branch.apply(this.copy.apply(name).put(name, value)).metadata();
    }

    @Override
    public Metadata<ObjectNode> with(final String name, final boolean value) {
        return this.branch.apply(this.copy.apply(name).put(name, value)).metadata();
    }
}
