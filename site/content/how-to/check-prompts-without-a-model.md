---
title: Check prompts without a model
description: Use the echo provider to assert on the rendered prompt in a JUnit test.
---

promptfoo's [`echo` provider](https://www.promptfoo.dev/docs/providers/echo/) returns the prompt that it receives. With it, a JUnit test can check what your templates produce, without an API key and without cost.

<p class="file">src/test/resources/prompts.yaml</p>

```yaml
prompts:
  - "Summarize this ticket in {{ language }}: {{ ticket }}"
providers:
  - echo
tests:
  - description: uses the language and the ticket
    vars:
      ticket: My order never arrived.
      language: [English, Portuguese]
    assert:
      - type: contains
        value: "in {{ language }}:"
```

<p class="file">src/test/java/com/example/PromptTest.java</p>

```java
package com.example;

import io.github.promptfoo4j.junit.PromptfooTest;

class PromptTest {

    @PromptfooTest("prompts.yaml")
    void rendersPrompts() {}
}
```

`language` is a list, so this file runs two tests.

A variable that does not exist is replaced by nothing, and the test still runs. To notice it, assert on the text around the variable, as this example does.

To check your assertions against a known answer instead, set [`providerOutput`](https://www.promptfoo.dev/docs/configuration/reference/#test-case) in the test case. The provider is not called.
