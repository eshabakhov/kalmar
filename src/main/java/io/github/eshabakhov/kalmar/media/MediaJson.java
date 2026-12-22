/*
 * Kalmar.
 */
package io.github.eshabakhov.kalmar.media;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.github.eshabakhov.kalmar.Data;
import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.Metadata;
import io.github.eshabakhov.kalmar.data.DataJson;
import io.github.eshabakhov.kalmar.metadata.MetadataJson;
import java.util.Objects;

/**
 * Jackson output with ordinary properties for metadata.
 * Example: {@code new MediaJson().data().with("title", "Kalmar").print()}.
 *
 * @since 0.1.0
 */
public final class MediaJson implements Media<ObjectNode> {

    /** Private tree shared by immutable branches. */
    private final ObjectNode node;

    /**
     * Create an empty JSON target.
     */
    public MediaJson() {
        this(JsonNodeFactory.instance.objectNode());
    }

    private MediaJson(final ObjectNode node) {
        this.node = node;
    }

    @Override
    public Data<ObjectNode> data() {
        return new DataJson(this, this::copy, MediaJson::new);
    }

    @Override
    public Metadata<ObjectNode> metadata() {
        return new MetadataJson(this, this::copy, MediaJson::new);
    }

    @Override
    public ObjectNode print() {
        return this.node.deepCopy();
    }

    private ObjectNode copy(final String name) {
        if (this.node.has(Objects.requireNonNull(name))) {
            throw new IllegalArgumentException(String.format("Duplicate JSON property %s", name));
        }
        return JsonNodeFactory.instance.objectNode().setAll(this.node);
    }
}
