---
title: Use models
description: Call OpenAI, Anthropic and Ollama models from a config file, and compare their answers with JUnit.
---

Use this guide to run a config file with `openai:`, `anthropic:` or `ollama:` providers. If your application already calls the model, [test that code]({=site.url('how-to/test-application-code')}) instead.

## Add the dependencies

You need `promptfoo4j-langchain4j`, and the LangChain4j module of each vendor that the file uses:

```xml
<dependency>
  <groupId>io.github.promptfoo4j</groupId>
  <artifactId>promptfoo4j-langchain4j</artifactId>
  <version>1.0.0-SNAPSHOT</version>
  <scope>test</scope>
</dependency>
<dependency>
  <groupId>dev.langchain4j</groupId>
  <artifactId>langchain4j-anthropic</artifactId>
  <version>1.25.0</version>
  <scope>test</scope>
</dependency>
```

| Provider | Module |
|---|---|
| `openai:` | `langchain4j-open-ai` |
| `anthropic:` | `langchain4j-anthropic` |
| `ollama:` | `langchain4j-ollama` |

If one is missing, the error names it.

## Declare the models

<p class="file">src/test/resources/models.yaml</p>

```yaml
prompts:
  - "Answer in one word. What is the topic of this ticket? {{ ticket }}"
providers:
  - anthropic:messages:claude-haiku-5-5
  - id: ollama:chat:llama3.2
    label: local
    config:
      temperature: 0
tests:
  - vars:
      ticket: I want my money back.
    assert:
      - type: icontains
        value: refund
```

<p class="file">src/test/java/com/example/ModelsTest.java</p>

```java
package com.example;

import io.github.promptfoo4j.junit.PromptfooTest;

class ModelsTest {

    @PromptfooTest("models.yaml")
    void findsTheTopic() {}
}
```

Each model is a separate JUnit test. [Model providers]({=site.url('reference/model-providers')}) lists the identifiers and the options of `config`.

## Set the key

Set the variable of the vendor, `OPENAI_API_KEY` or `ANTHROPIC_API_KEY`, before you run the tests:

```shell
export ANTHROPIC_API_KEY=...
mvn test -Dtest=ModelsTest
```

To read another variable, set its name in `apiKeyEnvar`. Do not write the key in the file. Ollama needs no key.

A missing key does not stop the other tests. Only the tests that call that model fail, and the message names the variable.

> [!IMPORTANT]
> These tests call a real service, and each run costs money. Keep them apart from the tests that run in every build, for example with a JUnit `@Tag`.

## Send a conversation

A prompt that is a JSON list with `role` and `content` is sent as separate messages:

<p class="file">src/test/resources/prompts/topic.json</p>

```json
[
  { "role": "system", "content": "Answer in one word." },
  { "role": "user", "content": "What is the topic of this ticket? {{ ticket }}" }
]
```

```yaml
prompts:
  - file://prompts/topic.json
```

Any other prompt is sent as one user message.

## Use the model of your application

If your application already has a LangChain4j `ChatModel`, for example one that Spring or Quarkus injects, annotate the field. You need only `promptfoo4j-langchain4j`, and it works with a model of any vendor:

<p class="file">src/test/java/com/example/ApplicationModelTest.java</p>

```java
package com.example;

import dev.langchain4j.model.chat.ChatModel;
import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ApplicationModelTest {

    @Autowired
    @PromptfooProvider("model")
    ChatModel model;

    @PromptfooTest("application-model.yaml")
    void findsTheTopic() {}
}
```

<p class="file">src/test/resources/application-model.yaml</p>

```yaml
prompts:
  - "Answer in one word. What is the topic of this ticket? {{ ticket }}"
providers:
  - java:model
tests:
  - vars:
      ticket: I want my money back.
    assert:
      - type: icontains
        value: refund
```

The key, the temperature and the other settings come from the application. `config` accepts only `inputCost` and `outputCost`. The field can also be the [judge]({=site.url('how-to/grade-with-a-rubric')}), with `provider: java:model`.

The repository has complete applications for [Spring Boot 4](https://github.com/promptfoo4j/promptfoo4j/tree/main/promptfoo4j-examples/spring-boot) and [Quarkus 4](https://github.com/promptfoo4j/promptfoo4j/tree/main/promptfoo4j-examples/quarkus).

To test an agent instead of a model, see [Test agents]({=site.url('how-to/test-agents')}).

## Use a compatible server

Many servers accept OpenAI's format. Set the address, and `apiKeyRequired: false` if there is no key:

```yaml
providers:
  - id: openai:chat:my-model
    config:
      apiBaseUrl: http://localhost:8000/v1
      apiKeyRequired: false
```

## Next steps

- [Grade answers with a rubric]({=site.url('how-to/grade-with-a-rubric')}), when there is no exact answer to compare with.
- [Limit cost and latency]({=site.url('how-to/limit-cost-and-latency')}).
- [Run tests in parallel]({=site.url('how-to/run-tests-in-parallel')}), because models are slow.
