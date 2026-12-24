---
title: Share defaults and filter combinations
description: Use defaultTest to avoid repetition, and filters to run only some prompts and providers.
---

## Share variables and assertions

Everything in `defaultTest` applies to every test case. Assertions are added to those of the case. If a variable is in both, the case wins:

<p class="file">src/test/resources/defaults.yaml</p>

```yaml
prompts:
  - id: "Answer in {{ language }}: {{ question }}"
    label: short
  - id: "You are a support agent. Answer in {{ language }}: {{ question }}"
    label: detailed
providers:
  - echo
defaultTest:
  vars:
    language: English
  assert:
    - type: contains
      value: "{{ question }}"
tests:
  - description: default language
    vars:
      question: Where is my order?
  - description: another language, one prompt
    prompts: [detailed]
    vars:
      question: Do you ship to Brazil?
      language: Portuguese
    assert:
      - type: contains
        value: Portuguese
```

This file runs three tests: the first case uses both prompts, and the second uses one.

## Ignore the default assertions

```yaml
tests:
  - vars:
      question: "?"
    options:
      disableDefaultAsserts: true
```

The variables and the other defaults still apply.

## Run only some prompts or providers

Add `prompts` or `providers` to a test case, or to `defaultTest`. Each item can be:

- a label or an identifier, such as `detailed` or `java:router`;
- a prefix, such as `java`, which matches `java:router` and `java:summarizer`;
- a pattern that ends with `*`, such as `first*`.

If nothing matches, the test case does not run. If no test case is left, JUnit reports an error.

## Repeat a case

Models can give a different answer each time. Run a case more than once with `repeat`:

```yaml
tests:
  - vars:
      question: Where is my order?
    options:
      repeat: 3
```

Each repetition is a separate test, and all of them must pass.
