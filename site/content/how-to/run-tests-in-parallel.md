---
title: Run tests in parallel
description: Turn on JUnit's parallel execution to spend less time waiting for slow providers.
---

Each combination is a JUnit test, so JUnit can run several at the same time. This helps when a provider waits for a remote service.

Create this file to turn it on:

<p class="file">src/test/resources/junit-platform.properties</p>

```properties
junit.jupiter.execution.parallel.enabled=true
junit.jupiter.execution.parallel.mode.default=same_thread
junit.jupiter.execution.parallel.config.strategy=fixed
junit.jupiter.execution.parallel.config.fixed.parallelism=8
```

Then choose which tests run in parallel:

<p class="file">src/test/java/com/example/ParallelTest.java</p>

```java
package com.example;

import io.github.promptfoo4j.junit.PromptfooTest;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

class ParallelTest {

    @Execution(ExecutionMode.CONCURRENT)
    @PromptfooTest("prompts.yaml")
    void rendersPrompts() {}
}
```

With `same_thread` as the default, your other tests continue to run one at a time.

## Before you turn it on

- The provider is called from several threads. The service behind it must allow that.
- `parallelism` is also the largest number of calls at the same time. Keep it below the rate limit of the service.
- Latency can increase under load. Review the limits of your `latency` assertions.
