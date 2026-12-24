---
title: Weight assertions
description: Use weights, thresholds and assertion sets to let a test pass with a good enough score.
---

By default, one failed assertion fails the test. Set a `threshold` to accept a lower score, and a `weight` to say what matters most.

## Accept a lower score

<p class="file">src/test/resources/weights.yaml</p>

```yaml
prompts:
  - "{{ answer }}"
providers:
  - echo
tests:
  - vars:
      answer: Your refund is on its way
    threshold: 0.7
    assert:
      - type: icontains
        value: refund
        weight: 3
      - type: regex
        value: '\.$'
```

The answer mentions the refund but has no final period. The score is 3 ÷ 4 = 0.75, so the test passes.

With a threshold, only the score decides. If an assertion must never fail, put it in another test case without a threshold.

## Accept one of several answers

Group assertions in an `assert-set`. The set counts as one assertion, with its own threshold and weight. Here, half of the set is enough:

<p class="file">src/test/resources/sets.yaml</p>

```yaml
prompts:
  - "{{ answer }}"
providers:
  - echo
tests:
  - vars:
      answer: We will send your money back.
    assert:
      - type: assert-set
        threshold: 0.5
        assert:
          - type: icontains
            value: refund
          - type: icontains
            value: money back
      - type: word-count
        value: { max: 20 }
```

For a simple list of words, `icontains-any` is shorter.

[How scoring works]({=site.url('explanation/how-scoring-works')}) explains the calculation in detail.
