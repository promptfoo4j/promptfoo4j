---
title: Why unsupported features are errors
description: Why promptfoo4j refuses a file with an unknown key instead of ignoring it.
---

promptfoo has many more features than promptfoo4j supports today. When a file uses one that is missing, there are two choices: ignore it or refuse the file. promptfoo4j refuses it.

## The cost of ignoring

Imagine a test case with two assertions: one checks a word, and the other uses a model to check the tone. If promptfoo4j ignored the second, the test would pass, with a green mark, and nobody would know that the tone was not checked.

A test exists to give confidence. One that skips a check without telling you takes confidence away, because you find out only when something fails in production.

The same applies to a typing error. In `asert`, the missing letter would remove all the assertions of the case, and a case without assertions passes.

## What you see instead

The error names the key and its position:

```text
tests[0].asert: "asert" is not supported by the Java engine
```

It appears when JUnit lists the tests, so no provider was called and nothing was spent.

## The exceptions

`outputPath`, `sharing` and `writeLatestResults` tell the original tool where to put its results. They do not change what is tested, so promptfoo4j ignores them and logs a warning. This lets a file work in both tools.

`tags`, `metadata` and the `description` of the file are accepted for the same reason.

## The price

This choice makes it harder to bring an existing file: you may have to change several things before the first test runs. The guide [Run an existing promptfoo file]({=site.url('how-to/run-an-existing-file')}) helps with that. We think that it is better to have this work once, in the open, than to have a doubt each time that a test passes.
