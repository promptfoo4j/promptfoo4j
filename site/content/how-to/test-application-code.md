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

If your service takes separate values instead of one text, add a record as a parameter. Each component receives the variable of the test case with the same name:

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

class GreeterTest {

    record Person(String name, String language) {}

    @PromptfooProvider("greeter")
    String greet(Person person) {
        String greeting = person.language().equals("Portuguese") ? "Olá" : "Hello";
        return greeting + ", " + person.name() + "!";
    }

    @PromptfooTest("greetings.yaml")
    void greets() {}
}
```

If a variable can be missing, declare it as `Optional<String>`. Otherwise, the test fails and the message names the variable. [JUnit annotations]({=site.url('reference/junit-annotations')}#variables-in-a-record) lists the types that a record can have.

You can declare the prompt, the variables or both. To receive all the variables without a type, use a `Map<String, Object>`.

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
