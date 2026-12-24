---
title: From one file to many tests
description: How promptfoo4j builds combinations from a config file and when it calls the providers.
---

A config file does not list tests. It lists prompts, providers and test cases, and the tests are their combinations. This is why a small file can produce many results, and why adding one line can double them.

## The multiplication

Take a file with two prompts, two providers and three test cases. It produces 2 × 2 × 3 = 12 tests:

| Test case | short, router A | long, router A | short, router B | long, router B |
|---|---|---|---|---|
| Refund | test 1 | test 2 | test 3 | test 4 |
| Login | test 5 | test 6 | test 7 | test 8 |
| Shipping | test 9 | test 10 | test 11 | test 12 |

Two things multiply it further. A variable with a list of texts creates a copy of the test case for each item, and `repeat` runs each combination again.

With a real model, each of these tests is a call that takes time and costs money. Before you add a provider or a list, multiply. [Filters](https://www.promptfoo.dev/docs/configuration/test-cases/#filtering-tests-by-prompt) leave out the combinations that you do not need.

## Why each combination is a test

promptfoo4j could run the whole file in one JUnit test and report the failures together. Separate tests are more useful:

- the name tells you which prompt, provider and case failed;
- you can run or debug only one of them in the IDE;
- JUnit can run them in parallel;
- one failure does not hide the others.

## Listing is not running

JUnit asks for the list of tests before it runs any. At that moment, promptfoo4j reads the file, validates it and creates the combinations. It does not call providers.

The provider is called later, after `@BeforeEach` and just before the test method. Your service can be prepared in `@BeforeEach`, as in any other test. An error in the file appears at once, before you pay for a call. If a provider fails, only its own test fails.
