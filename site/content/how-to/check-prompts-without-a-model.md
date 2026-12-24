---
title: Check prompts without a model
description: Use the echo provider to assert on the rendered prompt before you spend money on a model.
---

The `echo` provider returns the prompt that it receives. With it, you can check what your templates produce, without an API key and without cost.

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
      - type: contains
        value: My order never arrived.
      - type: word-count
        value: { max: 60 }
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

## Find missing variables

A variable that does not exist is replaced by nothing, and the test still runs. To notice it, assert on the text around the variable, as `"in {{ language }}:"` does above.

## Check the assertions instead

If you want to check your assertions against a known answer, set `providerOutput` in the test case. The provider is not called:

```yaml
tests:
  - providerOutput: The package arrives on Monday.
    assert:
      - type: icontains
        value: monday
```
