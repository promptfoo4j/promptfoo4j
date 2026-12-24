---
title: How scoring works
description: What a threshold changes in a JUnit test, and why an error has no score.
---

The way of scoring comes from promptfoo. Its documentation explains [weights](https://www.promptfoo.dev/docs/configuration/expected-outputs/#weighted-assertions), [thresholds](https://www.promptfoo.dev/docs/configuration/expected-outputs/#setting-a-score-requirement) and [assertion sets](https://www.promptfoo.dev/docs/configuration/expected-outputs/#grouping-assertions-via-assertion-sets). This page covers what they mean for a JUnit test.

## A threshold makes every check optional

Without a threshold, one failed assertion fails the JUnit test. With a threshold, only the score decides, and a test can pass with failed assertions.

This has a consequence that is easy to miss: a check that must never fail, such as “does not reveal personal data”, can be compensated by others. Keep it in a test case without a threshold.

## Weight zero is only information

As in promptfoo, an assertion with weight 0 always passes and does not change the score. Its own score is still recorded, so you can read it [in Java]({=site.url('reference/java-api')}#assertionresult). An `assert-set` is different: with weight 0 it does not change the score, but it can still fail the test.

If all the weights are 0, the score is 0.

## Errors have no score

If the provider throws an exception or an assertion has an invalid value, there is nothing to measure. The test fails as an error, whatever the threshold is. Otherwise a service that is offline could look like a low score, or even pass.
