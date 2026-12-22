/*
 * Media.
 */
package com.eshabakhov.media.data;

import com.eshabakhov.media.Data;
import com.eshabakhov.media.Media;
import com.eshabakhov.media.Metadata;
import com.eshabakhov.media.Printable;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.function.Function;

/**
 * JSON data context, e.g. {@code media.data().with("id", 1)}.
 *
 * @since 0.1.0
 */
public final class DataJson implements Data<ObjectNode> {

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
    public DataJson(
        final Media<ObjectNode> origin, final Function<String, ObjectNode> copy,
        final Function<ObjectNode, Media<ObjectNode>> branch
    ) {
        this.origin = origin;
        this.copy = copy;
        this.branch = branch;
    }

    @Override
    public Data<ObjectNode> data() {
        return this;
    }

    @Override
    public Metadata<ObjectNode> metadata() {
        return this.origin.metadata();
    }

    @Override
    public ObjectNode print() {
        return this.origin.print();
    }

    @Override
    public Data<ObjectNode> with(final String name, final String value) {
        return this.branch.apply(this.copy.apply(name).put(name, value)).data();
    }

    @Override
    public Data<ObjectNode> with(final String name, final long value) {
        return this.branch.apply(this.copy.apply(name).put(name, value)).data();
    }

    @Override
    public Data<ObjectNode> with(final String name, final double value) {
        return this.branch.apply(this.copy.apply(name).put(name, value)).data();
    }

    @Override
    public Data<ObjectNode> with(final String name, final boolean value) {
        return this.branch.apply(this.copy.apply(name).put(name, value)).data();
    }

    @Override
    public Data<ObjectNode> with(final String name, final Printable value) throws Exception {
        final ObjectNode result = this.copy.apply(name);
        result.set(name, value.print(this.branch.apply(result.objectNode())).print());
        return this.branch.apply(result).data();
    }

    @Override
    public Data<ObjectNode> with(final String name, final Iterable<? extends Printable> value)
        throws Exception {
        final ObjectNode result = this.copy.apply(name);
        final ArrayNode array = result.putArray(name);
        for (final Printable item : value) {
            array.add(item.print(this.branch.apply(result.objectNode())).print());
        }
        return this.branch.apply(result).data();
    }
}
