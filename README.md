<img src="docs/kalmar.svg" alt="Kalmar" height="64">

[![Java 21](https://img.shields.io/badge/Java-21-007396)](https://jdk.java.net/21/)
[![Qulice 0.35.2](https://img.shields.io/badge/Qulice-0.35.2-206957)](pom.xml)

**Kalmar** is a Java library that lets each object choose which data to print.
With a single `print` method, you can render the same object as XML, JSON,
or HTML via XSLT.

The interfaces live in `io.github.eshabakhov.kalmar`. Import implementations from
the subpackage named after their interface, such as
`io.github.eshabakhov.kalmar.media.MediaJson` or
`io.github.eshabakhov.kalmar.stylesheet.StylesheetClasspath`.

From the project root, install Kalmar in your local Maven repository.

```sh
mvn install
```

Add this dependency to your application's `pom.xml`.

```xml
<dependency>
    <groupId>io.github.eshabakhov</groupId>
    <artifactId>kalmar</artifactId>
    <version>0.2.0</version>
</dependency>
```

Try printing a book as XML. Call `metadata()` to write the ID as an attribute
and `data()` to write the title as a child element. Each call to `with` returns
a new context. You can switch contexts or call `print()` at any point.

```java
import io.github.eshabakhov.kalmar.Media;
import io.github.eshabakhov.kalmar.Printable;
import io.github.eshabakhov.kalmar.media.MediaXml;

final class Book implements Printable {
    private final long id;
    private final String title;

    Book(long id, String title) {
        this.id = id;
        this.title = title;
    }

    @Override
    public <T> Media<T> print(Media<T> media) {
        return media
            .metadata().with("id", this.id)
            .data().with("title", this.title);
    }

    public static void main(String[] args) {
        Book book = new Book(42, "A & B");
        System.out.println(book.print(new MediaXml("book")).print());
    }
}
```

```xml
<book id="42"><title>A &amp; B</title></book>
```

Both contexts accept `String`, `long`, `double`, and `boolean`. Only `data()`
accepts nested `Printable` objects and collections of them. Duplicate names raise
`IllegalArgumentException`. In JSON, data and metadata share the same property
names. In XML, an attribute and a child element can share a name. To print
repeated XML elements, pass the whole collection in one call to `with`.

## Print the same book as JSON

If your application doesn't already use Jackson 2, add the dependency
`com.fasterxml.jackson.core:jackson-databind:2.19.0`. Use [MediaJson][json]
in place of `MediaXml`. You can work with the resulting `ObjectNode`
directly or print it as a string.

```java
System.out.println(book.print(new MediaJson()).print());
```

```json
{"id":42,"title":"A & B"}
```

## Render a catalog as HTML

Copy [books.xsl][template] to `src/main/resources`. Wrap the XML target
in [MediaXslt][xslt] and load the template with [StylesheetClasspath][classpath].
Import `io.github.eshabakhov.kalmar.media.MediaXslt`,
`io.github.eshabakhov.kalmar.stylesheet.StylesheetClasspath`, and
`java.util.List`. Add `throws Exception` to `main` to propagate exceptions
from nested printers.

```java
MediaXslt page = new MediaXslt(
    new MediaXml("catalog"), new StylesheetClasspath("/books.xsl")
);
System.out.println(
    page.metadata().with("heading", "Reading list")
        .data().with("book", List.of(book))
        .print()
);
```

```html
<section><h1>Reading list</h1><p id="42">A &amp; B</p></section>
```

The stylesheet reads the heading from the catalog's `@heading` attribute
and the books from its `book` children. When migrating from 0.1.0, move
values from the constructor's parameter map into metadata or data and
replace references such as `$heading` with the corresponding XPath.

The collection name becomes the element name in XML and the array key in
JSON. An empty collection creates a JSON array. In XML it emits no elements
and leaves the name available for later use.

Each `MediaXslt` compiles its [Stylesheet][stylesheet] once. Reuse the same
target to render multiple catalogs. For inline XSLT, pass
`new StylesheetText(source)`. To load resources relative to an application
class, use `new StylesheetClasspath(Book.class, "books.xsl")`.

Use trusted XSLT 1.0 stylesheets. Classpath imports and includes must be
in the same directory as the main stylesheet. Inline stylesheets must be
self-contained.

## Add a format

Implement [Media][media] for the result type, [Data][data] for content, and
[Metadata][metadata] for scalar metadata. Each context returns a new branch
when it writes a value. See [MediaJson][json] for an example.

## How to contribute

Install [JDK 21][jdk] and [Maven][maven]. [Fork the repository][fork],
clone your fork, and open the project directory. Run `mvn -v` to check that
Maven uses JDK 21. Add a test for your change. To run a single test class,
use its name in the following command.

```sh
mvn -Dtest=MediaXmlTest test
```

Run the full test suite and Qulice before opening a [pull request][pr].

```sh
mvn clean verify -Pqulice
```

The `verify` phase checks for 100% line, branch, instruction, method, and
class coverage. Open `target/site/jacoco/index.html` to see the report.
Use `mvn test` to run tests without enforcing the coverage threshold.

If a test fails, check `target/surefire-reports` for details. Qulice prints
the file name, line number, and rule for each violation in the console.

Kalmar is available under the [MIT License](LICENSE).

[json]: src/main/java/io/github/eshabakhov/kalmar/media/MediaJson.java
[xslt]: src/main/java/io/github/eshabakhov/kalmar/media/MediaXslt.java
[media]: src/main/java/io/github/eshabakhov/kalmar/Media.java
[data]: src/main/java/io/github/eshabakhov/kalmar/Data.java
[metadata]: src/main/java/io/github/eshabakhov/kalmar/Metadata.java
[stylesheet]: src/main/java/io/github/eshabakhov/kalmar/Stylesheet.java
[classpath]: src/main/java/io/github/eshabakhov/kalmar/stylesheet/StylesheetClasspath.java
[template]: src/test/resources/books.xsl
[jdk]: https://adoptium.net/temurin/releases/?version=21
[maven]: https://maven.apache.org/install.html
[fork]: https://docs.github.com/articles/fork-a-repo
[pr]: https://docs.github.com/articles/creating-a-pull-request-from-a-fork
