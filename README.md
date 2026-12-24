# promptfoo4j

Run [promptfoo](https://github.com/promptfoo/promptfoo) evaluations as JUnit tests, in pure Java.

> **Status:** early design. There is no usable release yet, and the API below may change.

## Goal

Use the same `promptfooconfig.yaml` across Java, Node and Python teams, and compare prompts, models and test cases from your regular test suite, without installing Node.

```java
@PromptfooTest("promptfooconfig.yaml")
void evaluates(EvalResult result) {
    result.assertPassed();
}
```

Each combination of prompt, model and test case runs as its own JUnit test.

## Disclaimer

promptfoo4j is an independent project and is not affiliated with promptfoo.

## License

Licensed under the [Apache License 2.0](LICENSE).
