# Examples

Every example runs offline, without an API key. From the repository root:

```shell
mvn test -pl promptfoo4j-examples -am
```

| Example | Shows | Files |
|---|---|---|
| Prompt templates | Checking what each prompt version sends to the model, using the `echo` provider | `PromptTemplatesTest`, `prompts/promptfooconfig.yaml` |
| Ticket routing | Testing application code through a `java:` provider | `TicketRouterTest`, `routing/promptfooconfig.yaml` |
| Grading with a rubric | `llm-rubric` with a judge written in Java, which you can replace with a model | `SupportReplyTest`, `support/promptfooconfig.yaml` |
| Agents | Testing a system of LangChain4j agents, and the cost of all its calls | `SupportTeamTest`, `agents/promptfooconfig.yaml` |
| Comparing implementations | Weights, thresholds and additional checks in Java | `SummarizerComparisonTest`, `comparison/promptfooconfig.yaml` |

The application classes of these examples, in `src/main/java` are simple stand-ins for services that would call a model.

## Spring Boot 4 and Quarkus 4

[`spring-boot`](spring-boot) and [`quarkus`](quarkus) are complete applications with the same `POST /replies` endpoint, which answers a customer with a model called through LangChain4j. Their tests use the beans of the application:

| Provider | What it is |
|---|---|
| `java:assistant` | A method that calls the service of the application |
| `java:model` | The `ChatModel` that the framework injects in a field. It is also the judge of `llm-rubric` |

They are not modules of the main build, because each one uses the versions of its framework. Spring Boot needs Java 17, and Quarkus needs Java 21. Install the library first, from the repository root:

```shell
mvn install -DskipTests
```

Then run the tests in the directory of the application. A `FakeChatModel` answers, so they need no model:

```shell
mvn test
```

To run the same tests with a real model, start [Ollama](https://ollama.com) with `llama3.2`, and use the `ollama` profile:

```shell
SPRING_PROFILES_ACTIVE=ollama mvn test      # Spring Boot
mvn test -Dquarkus.test.profile=ollama      # Quarkus
```

A real model can give answers that do not pass. That is what these tests are for.

To run the application with Ollama, use `mvn spring-boot:run` or `mvn quarkus:dev`, and send a request:

```shell
curl -H 'Content-Type: application/json' \
  -d '{"customer": "Ana", "problem": "My order is late"}' localhost:8080/replies
```

## Readable names in Maven reports

IDEs show each combination by name. Maven Surefire writes only its index to the XML reports by default; see `usePhrasedTestCaseMethodName` in this module's `pom.xml` to show the full name.
