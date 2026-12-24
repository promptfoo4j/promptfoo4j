---
title: Limit cost and latency
description: Report the cost of a call from a provider, and fail tests that are too slow or too expensive.
---

## Limit the latency

Use promptfoo's [`latency`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#latency) assertion. The time of each provider call is always measured, so your provider does not need to report it. Only the call is measured, without `@BeforeEach` or the template.

## Limit the cost

promptfoo's [`cost`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#cost) assertion needs a provider that reports the cost, and promptfoo4j does not know the price of a call. Return a `ProviderResponse` with the cost in US dollars, calculated by your code:

<p class="file">src/test/java/com/example/CostTest.java</p>

```java
package com.example;

import io.github.promptfoo4j.core.ProviderResponse;
import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;

class CostTest {

    @PromptfooProvider("assistant")
    ProviderResponse ask(String prompt) {
        // Replace these values with the answer and the usage from your model client.
        return ProviderResponse.builder("Your order arrives on Monday.")
                .inputTokens(120)
                .outputTokens(9)
                .cost(0.0004)
                .build();
    }

    @PromptfooTest("cost.yaml")
    void answers() {}
}
```

<p class="file">src/test/resources/cost.yaml</p>

```yaml
prompts:
  - "{{ question }}"
providers:
  - java:assistant
tests:
  - vars:
      question: Where is my order?
    assert:
      - type: cost
        threshold: 0.001
      - type: latency
        threshold: 2000
```

If the provider does not report a cost, a `cost` assertion is an error, not a success.

## Record the cost without a limit

Leave out the threshold, and give the assertion a `metric` and `weight: 0`, as in [promptfoo's example](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#cost). You can then read the cost in Java, from the [result of the evaluation]({=site.url('how-to/add-checks-in-java')}).
