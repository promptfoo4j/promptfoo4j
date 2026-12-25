---
title: Java API
description: The public types of promptfoo4j-core that you use in tests, in providers and without JUnit.
---

These types are in the package `io.github.promptfoo4j.core`. Results, requests and responses are immutable.

## EvalResult

The result of one combination.

| Method | Returns | Description |
|---|---|---|
| `assertPassed()` | | Throws `AssertionError` if the declared assertions failed. |
| `passed()` | `boolean` | Whether the evaluation finished and passed. |
| `output()` | `String` | Answer of the provider. |
| `prompt()` | `String` | Prompt that was sent. |
| `score()` | `double` | Score of the test. |
| `latency()` | `Duration` | Time of the provider call. |
| `cost()` | `OptionalDouble` | Cost in US dollars, if it was reported. |
| `assertions()` | `List<AssertionResult>` | Result of each assertion, in order. |
| `evalCase()` | `EvalCase` | The combination: `displayName()`, `prompt()`, `provider()` and `vars()`. |
| `hasError()` | `boolean` | Whether the evaluation could not finish. |
| `error()` | `Optional<EvalExecutionException>` | Why it could not finish. |

If the evaluation could not finish, `assertPassed()`, `output()`, `prompt()`, `score()`, `latency()`, `cost()` and `assertions()` throw `EvalExecutionException`. With JUnit, the test method does not run in that case.

## AssertionResult

| Method | Returns | Description |
|---|---|---|
| `type()` | `String` | Type as written in the file, such as `not-contains`. |
| `expected()` | `Optional<String>` | Expected value after rendering, or the threshold. |
| `metric()` | `Optional<String>` | Name given in `metric`. |
| `passed()` | `boolean` | |
| `score()` | `double` | |
| `weight()` | `double` | |
| `reason()` | `String` | Explanation of the result. |
| `children()` | `List<AssertionResult>` | Results inside an `assert-set`. |

## Provider

A functional interface with one method:

```java
ProviderResponse call(ProviderRequest request) throws Exception;
```

It must be safe to call from several threads.

`ProviderRequest` has `prompt()` and `vars()`. The map of variables cannot be modified.

## ProviderResponse

```java
ProviderResponse.of("An answer");

ProviderResponse.builder("An answer")
        .inputTokens(120)
        .outputTokens(9)
        .cost(0.0004)
        .build();
```

Tokens and cost are optional and cannot be negative.

## ProviderFactory

Creates providers for the identifiers that it supports. It is found with `ServiceLoader`.

| Method | Description |
|---|---|
| `supports(ProviderSpec spec)` | Whether this factory creates the provider. |
| `create(ProviderSpec spec)` | Creates it, without calling an external service. |

`ProviderSpec` has `id()`, `label()`, `config()`, `displayName()`, `path()`, with the position in the file, and `env(name)`, which reads an environment variable or its replacement in the file. Its `toString()` shows the names of the options but not their values, which can contain credentials.

If more than one factory supports an identifier, `java:` and `echo` have priority over factories found with `ServiceLoader`.

## ProviderAdapter

Creates providers from the fields annotated with `@PromptfooProvider`. It is found with `ServiceLoader`, in the file `META-INF/services/io.github.promptfoo4j.core.ProviderAdapter`. It is experimental, and can change in any version.

| Method | Description |
|---|---|
| `supports(Class<?> type)` | Whether this adapter accepts fields declared with this type. |
| `create(Class<?> type, Supplier<?> target, ProviderSpec spec)` | Creates the provider, without reading `target` or calling an external service. |

`create` runs while JUnit lists the tests, before the field has a value. Call `target.get()` in each call of the provider and in the same thread, because each test can have its own object.

## EvalReport

Compares the results of a suite in an HTML page and in JSON. With `@PromptfooTest`, the [report]({=site.url('how-to/compare-in-a-report')}) is written for you.

| Method | Returns | Description |
|---|---|---|
| `EvalReport.of(String name, EvalSuite suite, Collection<EvalResult> results)` | `EvalReport` | Creates a report. The cases without a result appear as not run. |
| `writeTo(Path directory)` | `Path` | Writes `<name>.html` and `<name>.json`, and returns the HTML file. `com.example.SummarizerTest#summarizes` becomes `com.example.SummarizerTest.summarizes`. |
| `toHtml()`, `toJson()` | `String` | The content of each file. |

## TemplateEngine

Renders the templates of the file. It is found with `ServiceLoader`, in the file `META-INF/services/io.github.promptfoo4j.core.TemplateEngine`, and replaces [Jinjava]({=site.url('reference/templates-and-files')}#templates). More than one is an error. It is experimental, and can change in any version.

| Method | Description |
|---|---|
| `render(String template, Map<String, Object> vars)` | Returns the text. The environment variables are in `env`. Throws an exception if the template is invalid or uses a filter that does not exist. |

It must be safe to call from several threads, must not escape the text for HTML, and must not execute template syntax that is in the value of a variable.

## Run without JUnit

`EvalSuite` and `EvalRunner` run a file from any Java code:

<p class="file">src/main/java/com/example/RunFile.java</p>

```java
package com.example;

import io.github.promptfoo4j.core.EvalCase;
import io.github.promptfoo4j.core.EvalResult;
import io.github.promptfoo4j.core.EvalRunner;
import io.github.promptfoo4j.core.EvalSuite;
import java.nio.file.Path;
import java.util.List;

public class RunFile {

    public static void main(String[] args) {
        EvalSuite suite = EvalSuite.load(Path.of(args[0]));
        EvalRunner runner = EvalRunner.create(suite, List.of());
        for (EvalCase evalCase : suite.cases()) {
            EvalResult result = runner.run(evalCase);
            System.out.println((result.passed() ? "passed " : "failed ") + evalCase.displayName());
        }
    }
}
```

The project needs `promptfoo4j-core` in the compile scope. `java:` providers are only available with JUnit. Pass your own factories in the list.

## Exceptions

| Type | When |
|---|---|
| `ConfigException` | The file is invalid or uses something that is not supported. In a factory, create it with `ConfigException.at(path, message)`. |
| `EvalExecutionException` | A combination could not finish, for example because the provider failed. |
