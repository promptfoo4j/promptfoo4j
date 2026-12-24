---
title: Assertions
description: The 14 assertion types that promptfoo4j supports, and what is particular to each one here.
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
| [`assert-set`](https://www.promptfoo.dev/docs/configuration/expected-outputs/#grouping-assertions-via-assertion-sets) | Cannot contain another set. Does not accept `not-`. |

Every type except `assert-set` accepts the prefix `not-`, such as `not-contains`. Any other type is an [error]({=site.url('explanation/unsupported-features')}).

## Supported keys

`type`, `value`, `threshold`, `weight` and `metric`, as in promptfoo's [assertion properties](https://www.promptfoo.dev/docs/configuration/expected-outputs/#assertion-properties), and `assert` in a set. The name in `metric` is available [in Java]({=site.url('reference/java-api')}#assertionresult); there is no report that groups results by metric.

A `value` can use the variables of the test case, or be a `file://` path to a `.txt`, `.json`, `.yaml` or `.yml` file. The content of a file is not a template.

## Invalid values

An invalid value, such as text for `word-count`, is an execution error: the test fails even if it has a threshold. An invalid regular expression is a failed assertion.
