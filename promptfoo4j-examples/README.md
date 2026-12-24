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
| Comparing implementations | Weights, thresholds and additional checks in Java | `SummarizerComparisonTest`, `comparison/promptfooconfig.yaml` |

The application classes in `src/main/java` are simple stand-ins for services that would call a model.

## Readable names in Maven reports

IDEs show each combination by name. Maven Surefire writes only its index to the XML reports by default; see `usePhrasedTestCaseMethodName` in this module's `pom.xml` to show the full name.
