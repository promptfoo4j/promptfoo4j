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

## @PromptfooProvider

Makes a method available in the config file as `java:<name>`.

| Attribute | Default | Description |
|---|---|---|
| `value` | | Required. Name of the provider. |

| Part of the method | Accepted |
|---|---|
| Parameters | `String` for the rendered prompt, `Map` for the variables, both or none |
| Return type | `String` or `ProviderResponse` |
| Modifiers | Any visibility, static or not |

The method is searched for in the test class, its superclasses and interfaces, and then in the enclosing classes. Two methods with the same name in one class are an error.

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
