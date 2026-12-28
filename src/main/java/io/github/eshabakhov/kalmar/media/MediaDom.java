/*
 * XML and XSLT media support.
 */
package io.github.eshabakhov.kalmar.media;

import io.github.eshabakhov.kalmar.Data;
import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.Metadata;
import io.github.eshabakhov.kalmar.Printable;
import io.github.eshabakhov.kalmar.data.DataXml;
import io.github.eshabakhov.kalmar.metadata.MetadataXml;
import java.util.Objects;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.regex.Pattern;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * An XML tree with a renderer, e.g. {@code new MediaDom<>("book", Function.identity())}.
 *
 * @param <T> Rendered result
 * @since 0.1.0
 */
public final class MediaDom<T> implements Media<T> {

    /** Characters forbidden in XML 1.0. */
    private static final Pattern INVALID = Pattern.compile(
        "[^\\x09\\x0A\\x0D\\x20-\\x{D7FF}\\x{E000}-\\x{FFFD}\\x{10000}-\\x{10FFFF}]"
    );

    /** Protect DOM reads because the JDK may fill caches while traversing nodes. */
    private final Lock lock;

    /** Private DOM for this branch. */
    private final Document tree;

    /** Renderer applied to the completed tree. */
    private final Function<Document, T> renderer;

    /**
     * Create an empty document.
     *
     * @param root Element name
     * @param renderer Final transformation
     */
    MediaDom(final String root, final Function<Document, T> renderer) {
        this(MediaDom.create(root), renderer);
    }

    private MediaDom(final Document tree, final Function<Document, T> renderer) {
        this.tree = tree;
        this.lock = new ReentrantLock();
        this.renderer = renderer;
    }

    @Override
    public Data<T> data() {
        return new DataXml<>(this);
    }

    @Override
    public Metadata<T> metadata() {
        return new MetadataXml<>(this);
    }

    @Override
    public T print() {
        return this.renderer.apply(this.copy());
    }

    /**
     * Add a unique attribute to the root.
     *
     * @param name Attribute name
     * @param value Attribute text
     * @return New branch
     */
    public MediaDom<T> attribute(final String name, final String value) {
        final Document copy = this.copy();
        if (copy.getDocumentElement().hasAttribute(Objects.requireNonNull(name))) {
            throw new IllegalArgumentException(String.format("Duplicate XML attribute %s", name));
        }
        try {
            copy.getDocumentElement().setAttributeNS(null, name, MediaDom.text(name, value));
        } catch (final DOMException err) {
            throw new IllegalArgumentException(
                String.format("Invalid XML attribute %s", name), err
            );
        }
        return new MediaDom<>(copy, this.renderer);
    }

    /**
     * Add an element with a unique name among its siblings.
     *
     * @param name Element name
     * @param value Element text
     * @return New branch
     */
    public MediaDom<T> element(final String name, final String value) {
        final Document copy = this.copy(name);
        final Element root = copy.getDocumentElement();
        final Element child;
        try {
            child = copy.createElementNS(null, name);
        } catch (final DOMException err) {
            throw new IllegalArgumentException(String.format("Invalid XML element %s", name), err);
        }
        if (value == null) {
            child.setAttributeNS(
                XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, "xsi:nil", "true"
            );
        } else {
            child.setTextContent(MediaDom.text(name, value));
        }
        root.appendChild(child);
        return new MediaDom<>(copy, this.renderer);
    }

    /**
     * Import a sequence of nested documents into this scope.
     *
     * @param name Repeated element name
     * @param children Objects to print
     * @return New branch
     * @throws Exception If a nested printer fails
     */
    public MediaDom<T> append(final String name, final Iterable<? extends Printable> children)
        throws Exception {
        final Document copy = this.copy(name);
        for (final Printable child : children) {
            final Document nested = child.print(new MediaDom<>(name, Function.identity()))
                .print();
            copy.getDocumentElement().appendChild(
                copy.importNode(nested.getDocumentElement(), true)
            );
        }
        return new MediaDom<>(copy, this.renderer);
    }

    /**
     * Render a snapshot of this branch with a different output strategy.
     *
     * @param output Renderer for the new branch
     * @return Independent target
     */
    MediaDom<T> branch(final Function<Document, T> output) {
        return new MediaDom<>(this.copy(), output);
    }

    private Document copy(final String name) {
        Objects.requireNonNull(name);
        final Document copy = this.copy();
        Node child = copy.getDocumentElement().getFirstChild();
        while (child != null) {
            if (name.equals(child.getNodeName())) {
                throw new IllegalArgumentException(String.format("Duplicate XML element %s", name));
            }
            child = child.getNextSibling();
        }
        return copy;
    }

    private Document copy() {
        this.lock.lock();
        try {
            final Document copy = this.tree.getImplementation().createDocument(null, null, null);
            copy.appendChild(copy.importNode(this.tree.getDocumentElement(), true));
            return copy;
        } finally {
            this.lock.unlock();
        }
    }

    private static Document create(final String root) {
        try {
            final Document doc = DocumentBuilderFactory.newDefaultNSInstance()
                .newDocumentBuilder().newDocument();
            doc.appendChild(doc.createElementNS(null, Objects.requireNonNull(root)));
            return doc;
        } catch (final ParserConfigurationException | DOMException err) {
            throw new IllegalArgumentException(
                String.format("Cannot create XML root %s", root), err
            );
        }
    }

    private static String text(final String name, final String value) {
        final String text = Objects.toString(value, "");
        if (MediaDom.INVALID.matcher(text).find()) {
            throw new IllegalArgumentException(
                String.format("Invalid XML 1.0 character in %s", name)
            );
        }
        return text;
    }
}
