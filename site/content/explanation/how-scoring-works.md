---
title: How scoring works
description: How assertion results become one score, and what changes when you set a threshold.
---

In most unit tests, a check passes or fails. The answers of a language model are often partly right: the content is correct but the tone is wrong, or the answer is good but too long. Scores let you express that.

## From assertions to a score

Each assertion gives a score of 1 when it passes and 0 when it fails. The score of the test is the average, with each assertion counted as many times as its weight:

| Assertion | Passed | Score | Weight | Points |
|---|---|---|---|---|
| Mentions the topic | yes | 1 | 3 | 3 |
| Ends with a period | no | 0 | 1 | 0 |
| Has at most 12 words | yes | 1 | 1 | 1 |
| Total | | | 5 | 4 |

The score is 4 ÷ 5 = 0.8.

## Two ways to decide

What the score means depends on whether there is a threshold.

**Without a threshold**, every assertion must pass. The score is calculated but does not decide anything. In the example, the test fails.

**With a threshold**, only the score decides. With a threshold of 0.7, the same test passes, although one assertion failed.

This has a consequence that is easy to miss: with a threshold, no assertion is mandatory. A check that must never fail, such as “does not reveal personal data”, can be compensated by others. Keep it in a test case without a threshold.

## Weight zero

An assertion with weight 0 does not change the score. With a threshold, it is only information. Without a threshold it can still fail the test, because then every assertion must pass.

If all the weights are 0, the score is 0.

## Sets inside the test

An `assert-set` applies the same two rules to its own assertions. For the test, the whole set is one assertion, with one score and one weight. The score of the set can be a fraction, such as 0.5, and that fraction enters the average.

A set is useful for alternatives. “Mentions a refund or says money back” is a set of two, with a threshold of 0.5.

## Errors have no score

If the provider throws an exception or an assertion has an invalid value, there is nothing to measure. The test fails as an error, whatever the threshold is. Otherwise a service that is offline could look like a low score, or even pass.
