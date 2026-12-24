---
title: Compare two implementations
description: Run the same cases against two summarizers, then use weights and a threshold to decide what is good enough.
---

In this tutorial you will compare two ways to summarize a support ticket. Both will run against the same cases, and you will decide how good a summary has to be to pass.

Start from the project of the [first tutorial]({=site.url('tutorials/first-prompt-test')}).

## Add the two summarizers

As before, simple code takes the place of a model, so your results will match the ones on this page. One summarizer keeps the first sentence and the other keeps the first eight words:

<p class="file">src/main/java/com/example/Summarizer.java</p>

```java
package com.example;

import java.util.Arrays;

public class Summarizer {

    public String firstSentence(String text) {
        return text.substring(0, text.indexOf('.') + 1);
    }

    public String firstWords(String text) {
        String[] words = text.split("\\s+");
        return String.join(" ", Arrays.copyOf(words, Math.min(8, words.length)));
    }
}
```

## Describe a good summary

A good summary names the topic of the ticket, ends as a complete sentence and is short. Write that as three assertions. They go in `defaultTest`, so they apply to every case:

<p class="file">src/test/resources/summaries.yaml</p>

```yaml
prompts:
  - "{{ ticket }}"
providers:
  - id: java:first-sentence
    label: first sentence
  - id: java:first-words
    label: first words
defaultTest:
  assert:
    - type: icontains
      value: "{{ topic }}"
    - type: regex
      value: '\.$'
    - type: word-count
      value: { max: 12 }
tests:
  - description: broken product
    vars:
      topic: refund
      ticket: >-
        I want a refund because the lamp arrived broken.
        I bought it last week and I still have the receipt.
  - description: late delivery
    vars:
      topic: order
      ticket: >-
        My order is ten days late and nobody answers my emails.
        Please tell me where it is.
```

## Run both

<p class="file">src/test/java/com/example/SummarizerTest.java</p>

```java
package com.example;

import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;

class SummarizerTest {

    private final Summarizer summarizer = new Summarizer();

    @PromptfooProvider("first-sentence")
    String firstSentence(String prompt) {
        return summarizer.firstSentence(prompt);
    }

    @PromptfooProvider("first-words")
    String firstWords(String prompt) {
        return summarizer.firstWords(prompt);
    }

    @PromptfooTest("summaries.yaml")
    void summarizes() {}
}
```

Run only this class:

```shell
mvn test -Dtest=SummarizerTest
```

There are four tests: two cases for each summarizer. The two that use `first words` fail. Look at one of them:

```text
Expected output to match regex "\.$"
  ✓ icontains "refund"  1.00
  ✗ regex "\\.$"  0.00  Expected output to match regex "\.$"
  ✓ word-count {"max":12}  1.00
Output: I want a refund because the lamp arrived
```

The summary names the topic and is short, but it stops in the middle of a sentence.

To see both summarizers side by side, open `target/promptfoo4j/com.example.SummarizerTest-summarizes.html` in a browser. Select a cell that failed to see the same details.

## Decide what matters

Is that good enough? It depends on what you need. Suppose that naming the topic matters much more than the final period. Give the topic a larger weight, and set the lowest score that you accept:

```yaml
defaultTest:
  threshold: 0.7
  assert:
    - type: icontains
      value: "{{ topic }}"
      weight: 3
    - type: regex
      value: '\.$'
    - type: word-count
      value: { max: 12 }
```

Run the test again. Now all four pass. The score of `first words` is 0.8: four out of five points, because the topic is worth three, and the period and the length are worth one each.

## Make the threshold strict

Change the threshold to `0.9` and run it once more. The `first words` tests fail again, now with a different reason:

```text
Aggregate score 0.80 < 0.9 threshold
```

Set it back to `0.7` before you go on.

## What you have done

You compared two implementations with the same cases, described quality as assertions, and used weights and a threshold to choose what matters.

To understand the numbers, read about [weights](https://www.promptfoo.dev/docs/configuration/expected-outputs/#weighted-assertions) in promptfoo's documentation, and [How scoring works]({=site.url('explanation/how-scoring-works')}) in a JUnit test. To see every check that you can use, see [Assertions]({=site.url('reference/assertions')}).
