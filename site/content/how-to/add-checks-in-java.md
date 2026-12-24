---
title: Add checks in Java
description: Receive the evaluation result in the test method and use it in your own assertions.
---

Some checks are easier to write in Java, such as parsing the output or using a class of your application. Add an `EvalResult` parameter to the test method.

This config file has a [weight and a threshold](https://www.promptfoo.dev/docs/configuration/expected-outputs/#setting-a-score-requirement), so there is a score to check:

<p class="file">src/test/resources/weights.yaml</p>

```yaml
prompts:
  - "{{ answer }}"
providers:
  - echo
tests:
  - vars:
      answer: Your refund is on its way
    threshold: 0.7
    assert:
      - type: icontains
        value: refund
        weight: 3
      - type: regex
        value: '\.$'
```

<p class="file">src/test/java/com/example/JavaChecksTest.java</p>

```java
package com.example;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.promptfoo4j.core.EvalResult;
import io.github.promptfoo4j.junit.PromptfooTest;

class JavaChecksTest {

    @PromptfooTest("weights.yaml")
    void checksTheAnswer(EvalResult result) {
        assertTrue(Character.isUpperCase(result.output().charAt(0)));
        assertTrue(result.score() > 0.5);
    }
}
```

The method runs once for each combination. After it returns, the assertions of the file are checked too, so the test needs both to pass.

## Check the file first

If the method depends on the assertions of the file, call `assertPassed()` at the start. A failure is then reported before your own checks run:

```java
@PromptfooTest("weights.yaml")
void checksTheAnswer(EvalResult result) {
    result.assertPassed();
    // your checks
}
```

## Decide everything in Java

With `autoAssert = false`, a failed assertion in the file does not fail the test. Use it when the test method decides the outcome. The `EvalResult` parameter is then required:

```java
@PromptfooTest(value = "weights.yaml", autoAssert = false)
void reportsTheScore(EvalResult result) {
    if (!result.passed()) {
        System.out.println(result.evalCase().displayName() + ": " + result.score());
    }
}
```

If the provider throws an exception, the test fails in every case and the method does not run.

[Java API]({=site.url('reference/java-api')}) lists what `EvalResult` contains.
