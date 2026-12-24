---
title: Name tests in Maven reports
description: Configure Surefire to show each combination by name instead of by index.
---

IDEs show the name of each combination, such as `refund · ticket only · router`. Maven Surefire writes only the method name and an index in its XML reports, which many CI servers read:

```text
routesTickets()[1]
```

To write the full name, configure the reporter:

```xml
<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-surefire-plugin</artifactId>
  <version>3.7.0</version>
  <configuration>
    <statelessTestsetReporter
        implementation="org.apache.maven.plugin.surefire.extensions.junit5.JUnit5Xml30StatelessReporter">
      <usePhrasedTestCaseMethodName>true</usePhrasedTestCaseMethodName>
    </statelessTestsetReporter>
  </configuration>
</plugin>
```

This changes the names of all the parameterized and template tests in the project.

## Make the names shorter

The name has the description of the case, its variables if there is a list of values, the prompt and the provider. Add a `description` to the case and a `label` to prompts and providers:

```yaml
prompts:
  - id: file://prompts/summarize-v2.txt
    label: v2
providers:
  - id: java:summarizer
    label: production
tests:
  - description: late delivery
```

Without a description, the name shows the variables. Each text in the name is cut at 40 characters.
