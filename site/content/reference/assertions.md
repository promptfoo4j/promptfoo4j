---
title: Assertions
description: The 14 assertion types, their values, thresholds and failure rules.
---

## Keys

| Key | Default | Description |
|---|---|---|
| `type` | | Required. One of the types on this page. |
| `value` | | Expected value. Required by every type except `latency`, `cost` and `assert-set`. |
| `threshold` | | Limit used by `levenshtein`, `latency`, `cost` and `assert-set`. |
| `weight` | `1` | Weight in the score of the test. |
| `metric` | | Name for the result, available in Java. |

Every type except `assert-set` accepts the prefix `not-`, which inverts the result: `not-contains`, `not-regex`.

Texts in `value` are templates, so they can use the variables of the test case. A value can also be a `file://` path to a `.txt`, `.json`, `.yaml` or `.yml` file.

## Text

| Type | Value | Passes when the output |
|---|---|---|
| `equals` | any | Is exactly the value. If the value is an object or a list, the output is read as JSON and compared by content. |
| `contains` | text or number | Contains the value. |
| `contains-any` | list | Contains at least one item. |
| `contains-all` | list | Contains every item. |
| `icontains` | text or number | Contains the value, ignoring case. |
| `icontains-any` | list | Contains at least one item, ignoring case. |
| `icontains-all` | list | Contains every item, ignoring case. |
| `starts-with` | text or number | Starts with the value. |
| `regex` | text | Has a part that matches the Java regular expression. |

For the types that take a list, you can write one text with commas instead: `refund, money back`. Put an item in double quotes if it contains a comma.

```yaml
assert:
  - type: icontains-any
    value: [refund, money back]
  - type: not-contains
    value: As an AI
```

## Size and similarity

| Type | Value | Threshold | Passes when |
|---|---|---|---|
| `word-count` | number | | The output has exactly this number of words. |
| `word-count` | `min` and `max`, or one of them | | The number of words is in the range, limits included. |
| `levenshtein` | text | `5` by default | The number of characters to change is not greater than the threshold. |

```yaml
assert:
  - type: word-count
    value: { min: 5, max: 40 }
  - type: levenshtein
    value: Your order arrives on Monday.
    threshold: 3
```

## Cost and time

| Type | Threshold | Passes when |
|---|---|---|
| `latency` | Required, in milliseconds | The provider call did not take longer. |
| `cost` | Required, in US dollars | The reported cost is not greater. |

`cost` needs a provider that reports the cost. Otherwise the evaluation is an error. The threshold is optional if the assertion has a `metric` and `weight: 0`. The assertion then always passes, and its score is the cost.

## Groups

`assert-set` contains other assertions in `assert`, and counts as one:

```yaml
assert:
  - type: assert-set
    threshold: 0.5
    weight: 2
    assert:
      - type: icontains
        value: refund
      - type: icontains
        value: money back
```

Without a threshold, every assertion in the set must pass. A set cannot contain another set.

## Invalid values

An invalid value, such as text for `word-count`, is an execution error: the test fails even if it has a threshold. An invalid regular expression is a failed assertion.
