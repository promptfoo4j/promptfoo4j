# Documentation site

The documentation of promptfoo4j, built with [Quarkus Roq](https://iamroq.dev). It requires Java 21 or later.

Edit it with live reload, from this directory:

```shell
mvn quarkus:dev -Dquarkus.http.port=9999
```

Generate the static files in `target/roq`:

```shell
QUARKUS_ROQ_GENERATOR_BATCH=true mvn package quarkus:run
```

The Site workflow publishes the `main` branch at https://promptfoo4j.github.io/promptfoo4j/.

## Structure

The content follows [Diátaxis](https://diataxis.fr). Before you add a page, decide which need it serves:

| Directory | Need |
|---|---|
| `content/tutorials` | Learning, with a complete path that always works |
| `content/how-to` | Finishing a task, for readers who know the basics |
| `content/reference` | Looking up facts |
| `content/explanation` | Understanding how something works and why |

Add each page to `data/book.yml` too. It defines the contents, the numbers and the order of the previous and next links.

Do not repeat promptfoo's [documentation](https://www.promptfoo.dev/docs/intro/). Link to the section that explains the format, and write only what is particular to promptfoo4j: what is supported, what differs and how it works with JUnit. Check in the code that both behave the same before you link. Tutorials are the exception, because the reader must be able to finish them without leaving the page.

Write Qute expressions as `{=...}`. Text such as `{{ ticket }}` is not evaluated. To show the name of a file, put `<p class="file">path</p>` before its code block.
