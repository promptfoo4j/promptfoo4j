---
title: JUnit annotations
description: "@PromptfooTest and @PromptfooProvider, their attributes, and the life cycle of a test."
---

Both annotations are in the package `io.github.promptfoo4j.junit`.

## @PromptfooTest

Runs a config file, with one JUnit test for each combination. Use it on a method, or on an annotation of your own.

| Attribute | Default | Description |
|---|---|---|
| `value` | `promptfooconfig.yaml` | Config file, looked up on the classpath and then in the working directory. |
| `autoAssert` | `true` | Whether failed assertions in the file fail the test. If `false`, the method must have an `EvalResult` parameter. |

The method can have an `EvalResult` parameter, and any other parameter that a JUnit extension resolves.

A file inside a JAR cannot be used.

After the last combination, the method writes a [report]({=site.url('how-to/compare-in-a-report')}) in `target/promptfoo4j`, or `build/promptfoo4j` with Gradle. The files are named after the class and the method, such as `com.example.SummarizerTest.summarizes.html`. If they cannot be written, there is a warning in the log and the tests do not fail.

## @PromptfooProvider

Makes a method or a field available in the config file as `java:<name>`.

| Attribute | Default | Description |
|---|---|---|
| `value` | | Required. Name of the provider. |

| Part of the method | Accepted |
|---|---|
| Parameters | `String` for the rendered prompt, and a [record](#variables-in-a-record) or a `Map` for the variables. All are optional. |
| Return type | `String` or `ProviderResponse` |
| Modifiers | Any visibility, static or not |

| Type of the field | Options in `config` |
|---|---|
| `Provider` | None |
| LangChain4j's `ChatModel`, or a class that implements it, with `promptfoo4j-langchain4j` | `inputCost` and `outputCost` |
| An [agent of LangChain4j]({=site.url('how-to/test-agents')}), with `promptfoo4j-langchain4j-agentic` | `inputCost` and `outputCost` |
| Any type that a [`ProviderAdapter`]({=site.url('reference/java-api')}#provideradapter) supports | The ones that the adapter accepts |

A field can have any visibility and can be static. It is read each time the provider is called, so it can be injected or set in a `@BeforeEach` method. If it is `null` at that moment, the test fails.

Methods and fields are searched for in the test class, its superclasses and interfaces, and then in the enclosing classes. Two with the same name in one class are an error.

### Variables in a record

Each component of the record receives the variable with the same name. Variables without a component are ignored.

| Component | Value in the file |
|---|---|
| `String` | Text |
| `int`, `long` | An integer |
| `double`, `BigDecimal` | A number |
| `boolean` | `true` or `false` |
| Another record, `Map<String, T>` | An object |
| `List<T>` | A list |
| `Optional<T>` | Any of these. Empty if the variable is not set or is `null`. |
| `Object` | Anything |

Values are not converted from one type to another: the text `"2"` is not accepted as an `int`. A component of any other type is an error when JUnit lists the tests. A variable that is missing or has another type fails only the test that uses it.

In a method that is the judge of [`llm-rubric`]({=site.url('reference/assertions')}#llm-rubric), `output` and `rubric` are also variables.

## Order of events

1. JUnit lists the tests. The file is read and validated, and combinations are created. No provider is called.
2. For each test, `@BeforeEach` methods run.
3. The provider is called and the assertions are checked.
4. The test method runs.
5. If `autoAssert` is `true` and the method did not fail, failed assertions in the file fail the test.
6. `@AfterEach` methods run.

## Outcomes

| Situation | Result |
|---|---|
| Invalid file, unsupported key or no combination | One error for the whole method. No test runs. |
| The provider throws an exception | The test fails with `EvalExecutionException`. The method does not run. |
| The provider calls `Assumptions` and the assumption fails | The test is skipped. |
| An assertion in the file fails | The test fails with `AssertionError`, unless `autoAssert` is `false`. |

## Test names

A name has these parts, separated by ` · `:

- the `description` of the test case, or its variables if there is no description;
- the variables in square brackets, if the test case has a description and more than one set of values;
- the label of the prompt;
- the label of the provider;
- the number of the repetition, such as `#2`, if there is more than one.

Each text is cut at 40 characters.
