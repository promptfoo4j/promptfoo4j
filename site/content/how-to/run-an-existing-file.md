---
title: Run an existing promptfoo file
description: Bring a promptfooconfig.yaml from a Node or Python project and run it with JUnit.
---

Use this guide if you already have a promptfoo config file. The file can stay where it is, and the original tool can keep using it.

## Put the file where the test can find it

`@PromptfooTest` looks for the file on the classpath first, and then in the working directory. Either copy it to `src/test/resources`, or point to a file elsewhere in the repository:

```java
@PromptfooTest("../prompts/promptfooconfig.yaml")
void evaluates() {}
```

Paths that start with `file://` are relative to the config file. [Templates and files]({=site.url('reference/templates-and-files')}) lists the formats that promptfoo4j can load.

## Connect the providers

Providers of OpenAI, Anthropic and Ollama work after you [add their dependencies]({=site.url('how-to/use-models')}). Change any other provider to a `java:` one, and call the model from that method with the client that your application already uses:

```yaml
providers:
  - id: java:assistant
    label: assistant
```

[Test your application code]({=site.url('how-to/test-application-code')}) shows how to write the method. The original promptfoo does not know `java:` providers. To use the same file in both tools, keep the test cases in a separate file and share only that:

<p class="file">src/test/resources/shared/promptfooconfig.yaml</p>

```yaml
prompts:
  - "{{ ticket }}"
providers:
  - java:router
tests: file://cases.yaml
```

<p class="file">src/test/resources/shared/cases.yaml</p>

```yaml
- description: refund
  vars:
    ticket: I want a refund.
  assert:
    - type: equals
      value: billing
```

## Run it and read the errors

Run the test. If the file uses something that promptfoo4j does not support, no test runs, and the message names the key and where it is:

```text
tests[0].assert[0].type: "javascript" is not supported by the Java engine
```

Only the first problem is reported, so expect to repeat this step.

## Replace what is not supported

| In your file | What to do |
|---|---|
| `llm-rubric` without a judge | [Choose one]({=site.url('how-to/grade-with-a-rubric')}#choose-the-judge). |
| Other checks that use a model, such as `similar` | Use `llm-rubric`, or move the check to Java. See [Add checks in Java]({=site.url('how-to/add-checks-in-java')}). |
| `is-json`, `contains-json` | Parse the output in Java. |
| `javascript`, `python`, `transform` | Move the code to the test method or to the provider. |
| Test cases in CSV | Convert them to YAML or JSON. |
| Prompts without `file://` | Add the prefix: `file://prompt.txt`. |
| `outputPath`, `sharing`, `writeLatestResults` | Nothing. They are ignored, with a warning. |

[Compatibility with promptfoo]({=site.url('reference/compatibility')}) has the complete list, and the cases where the same file can give a different result.
