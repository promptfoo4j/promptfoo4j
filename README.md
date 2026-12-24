# promptfoo4j

Run [promptfoo](https://github.com/promptfoo/promptfoo) evaluations as JUnit tests, in pure Java.

> **Status:** early development. There is no release yet, and the API may change.

## Goal

Use the same `promptfooconfig.yaml` across Java, Node and Python teams, and compare prompts, models and test cases from your regular test suite, without installing Node.

```java
@PromptfooTest("promptfooconfig.yaml")
void evaluates(EvalResult result) {
    result.assertPassed();
}
```

Each combination of prompt, model and test case runs as its own JUnit test. An [HTML report](https://promptfoo4j.github.io/promptfoo4j/how-to/compare-in-a-report) compares them side by side.

![Report with two summarizers in columns, two test cases in rows, and the details of a failure](site/public/images/report.webp)

Read the [documentation](https://promptfoo4j.github.io/promptfoo4j/), or see the [examples](promptfoo4j-examples), which run without an API key.

## Building

Requires Java 17 or later and Maven.

```shell
mvn verify
```

The documentation site is a [separate project](site).

## Disclaimer

promptfoo4j is an independent project and is not affiliated with promptfoo.

## License

Licensed under the [Apache License 2.0](LICENSE).
