---
title: Your first prompt test
description: Create a project, test a ticket router with a promptfoo config file, and read your first failure.
---

In this tutorial you will test a small class that sends support tickets to the right team. You will write the test cases in a promptfoo config file, run them with JUnit, watch one fail and fix it.

You need Java 17 or later and Maven. You do not need Node, an API key or any experience with promptfoo.

## Create the project

Create an empty directory called `ticket-router`, with this `pom.xml`. promptfoo4j has no release yet, so the file declares the repository of its snapshots:

<p class="file">pom.xml</p>

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.example</groupId>
  <artifactId>ticket-router</artifactId>
  <version>1.0.0</version>

  <properties>
    <maven.compiler.release>17</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  </properties>

  <repositories>
    <repository>
      <id>central-snapshots</id>
      <url>https://central.sonatype.com/repository/maven-snapshots/</url>
      <releases>
        <enabled>false</enabled>
      </releases>
      <snapshots>
        <enabled>true</enabled>
      </snapshots>
    </repository>
  </repositories>

  <dependencies>
    <dependency>
      <groupId>io.github.promptfoo4j</groupId>
      <artifactId>promptfoo4j</artifactId>
      <version>1.0.0-SNAPSHOT</version>
      <scope>test</scope>
    </dependency>
    <dependency>
      <groupId>org.junit.jupiter</groupId>
      <artifactId>junit-jupiter</artifactId>
      <version>5.10.5</version>
      <scope>test</scope>
    </dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <artifactId>maven-surefire-plugin</artifactId>
        <version>3.7.0</version>
      </plugin>
    </plugins>
  </build>
</project>
```

Now add the class to test. In a real application it would call a language model. Here it looks for words, so the results are the same every time you run it:

<p class="file">src/main/java/com/example/TicketRouter.java</p>

```java
package com.example;

import java.util.Locale;

public class TicketRouter {

    public String route(String ticket) {
        String text = ticket.toLowerCase(Locale.ROOT);
        if (text.contains("refund") || text.contains("charged")) {
            return "billing";
        }
        if (text.contains("password") || text.contains("log in")) {
            return "accounts";
        }
        return "support";
    }
}
```

## Write the config file

The config file has three parts: **prompts**, the text to send; **providers**, what receives the text and answers; and **tests**, the inputs and what you expect back.

<p class="file">src/test/resources/promptfooconfig.yaml</p>

```yaml
prompts:
  - "{{ ticket }}"
providers:
  - java:router
tests:
  - description: refund
    vars:
      ticket: I want a refund.
    assert:
      - type: equals
        value: billing
  - description: login
    vars:
      ticket: I cannot log in since yesterday.
    assert:
      - type: equals
        value: accounts
```

`{{ ticket }}` is replaced by the variable of each test. `java:router` is a provider that you will write in Java now.

## Connect it to JUnit

<p class="file">src/test/java/com/example/TicketRouterTest.java</p>

```java
package com.example;

import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;

class TicketRouterTest {

    private final TicketRouter router = new TicketRouter();

    @PromptfooProvider("router")
    String route(String prompt) {
        return router.route(prompt);
    }

    @PromptfooTest
    void routesTickets() {}
}
```

`@PromptfooProvider("router")` makes the method available as `java:router`. `@PromptfooTest` reads `promptfooconfig.yaml` and runs each test case. The body is empty because the checks are in the file.

Run it from the `ticket-router` directory:

```shell
mvn test
```

The end of the output shows two tests, one for each case:

```text
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
```

If you open the class in your IDE and run it there, you will see each test with its name, such as `refund · {{ ticket }} · router`.

## See a test fail

Customers do not always use the words you expect. Add a third case to the end of the file:

```yaml
  - description: invoice
    vars:
      ticket: My invoice is wrong.
    assert:
      - type: equals
        value: billing
```

Run `mvn test` again. The new test fails, and the message shows what was expected and what the router returned:

```text
Expected output to equal "billing"
  ✗ equals "billing"  0.00  Expected output to equal "billing"
Output: support
```

The router does not know the word "invoice". Change the first condition in `TicketRouter`:

```java
        if (text.contains("refund") || text.contains("charged") || text.contains("invoice")) {
```

Run the tests once more. All three pass.

## Add a second prompt

So far there is one prompt. Suppose you also want to send the ticket with an introduction. Add it to the list, with labels that make the test names easy to read:

```yaml
prompts:
  - id: "{{ ticket }}"
    label: ticket only
  - id: "A customer wrote: {{ ticket }}"
    label: with introduction
```

Run `mvn test`. Without a change to the Java code, there are now six tests: three cases, each with two prompts.

```text
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
```

This is the main idea of promptfoo: you list prompts, providers and cases, and every combination is tested.

## What you have done

You wrote test cases in a promptfoo config file, connected them to a Java method, fixed a failure and tested two prompts without repeating a case.

Next, [compare two implementations]({=site.url('tutorials/compare-two-implementations')}) of the same service. If you want to connect a service that calls a model, see [Test your application code]({=site.url('how-to/test-application-code')}).
