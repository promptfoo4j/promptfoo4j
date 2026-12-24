---
title: Test your application code
description: Write a java provider that connects a promptfoo config file to a service in your application.
---

A `java:` provider is a method of the test class. It receives the rendered prompt and returns an answer. Use it to test a service, whether it calls a model or not.

## Return text

Annotate a method that takes a `String` and returns a `String`, and use its name in the config file as `java:<name>`:

```java
@PromptfooProvider("router")
String route(String prompt) {
    return router.route(prompt);
}
```

```yaml
providers:
  - java:router
```

## Use the variables

If your service takes separate values instead of one text, add a `Map<String, Object>` parameter. It contains the variables of the test case, and you cannot modify it:

<p class="file">src/test/resources/greetings.yaml</p>

```yaml
prompts:
  - "Greet {{ name }}"
providers:
  - java:greeter
tests:
  - vars:
      name: Ana
      language: Portuguese
    assert:
      - type: equals
        value: Olá, Ana!
```

<p class="file">src/test/java/com/example/GreeterTest.java</p>

```java
package com.example;

import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;
import java.util.Map;

class GreeterTest {

    @PromptfooProvider("greeter")
    String greet(Map<String, Object> vars) {
        String greeting = vars.get("language").equals("Portuguese") ? "Olá" : "Hello";
        return greeting + ", " + vars.get("name") + "!";
    }

    @PromptfooTest("greetings.yaml")
    void greets() {}
}
```

You can declare the prompt, the variables or both.

## Prepare the service before each test

The provider is called after `@BeforeEach`, on the same instance as the test. Create the service there if it needs setup:

<p class="file">src/test/java/com/example/PreparedRouterTest.java</p>

```java
package com.example;

import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;
import org.junit.jupiter.api.BeforeEach;

class PreparedRouterTest {

    private TicketRouter router;

    @BeforeEach
    void createRouter() {
        router = new TicketRouter();
    }

    @PromptfooProvider("router")
    String route(String prompt) {
        return router.route(prompt);
    }

    @PromptfooTest("shared/promptfooconfig.yaml")
    void routesTickets() {}
}
```

## Skip when a model is not available

Use a JUnit assumption in the provider. The tests are then reported as skipped, not as failed:

```java
@PromptfooProvider("assistant")
String ask(String prompt) {
    Assumptions.assumeTrue(System.getenv("API_KEY") != null, "API_KEY is not set");
    return assistant.ask(prompt);
}
```

## Share a provider between classes

Put the method in a superclass, or in the enclosing class if you use `@Nested`. To share it between projects, see [Add a provider type]({=site.url('how-to/add-a-provider-type')}).
