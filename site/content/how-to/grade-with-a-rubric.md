---
title: Grade answers with a rubric
description: Use llm-rubric to let a model, or your own code, decide if an answer meets a rubric.
---

promptfoo's [`llm-rubric`](https://www.promptfoo.dev/docs/configuration/expected-outputs/model-graded/llm-rubric/) assertion asks a judge if an output meets a rubric written in plain text. Use it for qualities that a fixed text cannot check, such as tone.

## Choose the judge

promptfoo4j never chooses a judge for you, because it could spend money on a model that you did not select. Without one, the file is refused.

Set it once, in `defaultTest`:

<p class="file">src/test/resources/tone.yaml</p>

```yaml
prompts:
  - "{{ problem }}"
providers:
  - java:support
defaultTest:
  options:
    provider: anthropic:messages:claude-haiku-5-5
tests:
  - vars:
      problem: My order is ten days late.
    assert:
      - type: llm-rubric
        value: Apologizes for the problem
        threshold: 0.8
      - type: not-llm-rubric
        value: Blames the customer
```

The `options` of a test case replace it, and `provider` in the assertion replaces both. The judge can be the identifier or the label of an item of `providers`, any other identifier, or an object with `id` and `config`.

A judge that is a model needs [the same dependencies and key]({=site.url('how-to/use-models')}) as any other model.

## Grade with your own code

The judge can be a `java:` provider, with a client that your application already uses, or with no model at all. This one needs only `promptfoo4j`:

<p class="file">src/test/resources/tone-in-java.yaml</p>

```yaml
prompts:
  - "{{ problem }}"
providers:
  - java:support
tests:
  - vars:
      problem: My order is ten days late.
    assert:
      - type: llm-rubric
        value: Apologizes for the problem
        provider: java:judge
```

<p class="file">src/test/java/com/example/ToneTest.java</p>

```java
package com.example;

import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;

class ToneTest {

    record Grading(String output, String rubric) {}

    @PromptfooProvider("support")
    String reply(String prompt) {
        return "I am sorry about that. I am checking your order.";
    }

    @PromptfooProvider("judge")
    String judge(String prompt, Grading grading) {
        // Send the prompt to a model here. The record has the values that it is about.
        boolean apologizes = grading.output().contains("sorry");
        return "{\"pass\": " + apologizes + ", \"reason\": \"looked for an apology\"}";
    }

    @PromptfooTest("tone-in-java.yaml")
    void apologizes() {}
}
```

## Change the instructions

`rubricPrompt` replaces the prompt that the judge receives. It goes next to `provider`, in the assertion or in `options`, and it can use `output`, `rubric` and the variables of the test case:

```yaml
defaultTest:
  options:
    provider: anthropic:messages:claude-haiku-5-5
    rubricPrompt: |
      Answer only with JSON: {"pass": true or false, "score": 0 to 1, "reason": "..."}
      Text: {{ output }}
      Rule: {{ rubric }}
```

## Understand a failure

- If the judge says that the output does not meet the rubric, the assertion fails, and the message shows the reason given by the judge.
- If the judge cannot be called, or does not answer with JSON, the evaluation has an error, also with `not-llm-rubric`. See [Assertions]({=site.url('reference/assertions')}#llm-rubric).

A model can give different verdicts to the same text. Keep each rubric about one thing, and use [`repeat`]({=site.url('reference/configuration-file')}#test-cases) to see how stable it is.
