---
title: Assertions
description: The 15 assertion types that promptfoo4j supports, and what is particular to each one here.
---

promptfoo documents [how assertions work](https://www.promptfoo.dev/docs/configuration/expected-outputs/) and [what each type checks](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/). This page lists the types that promptfoo4j supports, and what you need to know to use them here.

## Supported types

| Type | In promptfoo4j |
|---|---|
| [`equals`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#equality) | An object or a list is compared with the output by content, as JSON. |
| [`contains`, `icontains`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#contains) | |
| [`contains-any`, `icontains-any`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#contains-any) | Also accepts one text with commas: `refund, money back`. |
| [`contains-all`, `icontains-all`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#contains-all) | Also accepts one text with commas. |
| [`starts-with`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#starts-with) | |
| [`regex`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#regex) | Uses the syntax of Java. |
| [`word-count`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#word-count) | |
| [`levenshtein`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#levenshtein-distance) | The threshold is `5` by default. |
| [`latency`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#latency) | `threshold` is required. Measures only the call to the provider. |
| [`cost`](https://www.promptfoo.dev/docs/configuration/expected-outputs/deterministic/#cost) | Needs a provider that [reports the cost]({=site.url('how-to/limit-cost-and-latency')}). `threshold` is required, unless there is a `metric` and `weight: 0`. |
| [`llm-rubric`](https://www.promptfoo.dev/docs/configuration/expected-outputs/model-graded/llm-rubric/) | Needs a judge. See [below](#llm-rubric). |
| [`assert-set`](https://www.promptfoo.dev/docs/configuration/expected-outputs/#grouping-assertions-via-assertion-sets) | Cannot contain another set. Does not accept `not-`. |

Every type except `assert-set` accepts the prefix `not-`, such as `not-contains`. Any other type is an [error]({=site.url('explanation/unsupported-features')}).

## Supported keys

`type`, `value`, `threshold`, `weight` and `metric`, as in promptfoo's [assertion properties](https://www.promptfoo.dev/docs/configuration/expected-outputs/#assertion-properties), and `assert` in a set. `llm-rubric` also accepts `provider` and `rubricPrompt`. The name in `metric` is available [in Java]({=site.url('reference/java-api')}#assertionresult); there is no report that groups results by metric.

A `value` can use the variables of the test case, or be a `file://` path to a `.txt`, `.json`, `.yaml` or `.yml` file. The content of a file is not a template.

## llm-rubric

The judge is the `provider` of the assertion, of the `options` of the test case or of the `options` of `defaultTest`, in this order. If there is none, the file is refused. [Grade answers with a rubric]({=site.url('how-to/grade-with-a-rubric')}) has examples.

The default prompt is the same as promptfoo's. `rubricPrompt` can be a text, a list of messages, or a `file://` path to a `.txt`, `.md`, `.json`, `.yaml` or `.yml` file, and it is found in the same order.

The judge must answer with a JSON object. Text around it is ignored.

| Field | Meaning |
|---|---|
| `pass` | `true`, `1`, `yes`, `y` or `pass` is a success. Any other value is a failure. |
| `score` | A number. Without it, the score is 1 or 0, according to `pass`. |
| `reason` | Shown in the result. |

- With a `threshold`, the score must also reach it.
- Without `pass`, the score decides: it must reach the `threshold`, or be greater than 0.
- `not-llm-rubric` inverts the result, and the score becomes 1 minus the score.
- An answer without JSON, or without `pass` and `score`, is an execution error, and not a failed assertion.

## Invalid values

An invalid value, such as text for `word-count`, is an execution error: the test fails even if it has a threshold. An invalid regular expression is a failed assertion.
