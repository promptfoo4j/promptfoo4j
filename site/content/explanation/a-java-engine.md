---
title: A Java engine for a shared format
description: What promptfoo4j shares with promptfoo, what it does not, and why it does not run Node.
---

promptfoo is a tool written in TypeScript. promptfoo4j is not a wrapper around it. It is a separate engine, written in Java, that reads the same config files.

## The format is the shared part

A config file with prompts and test cases is useful to people who do not write Java: a product manager can add a case, and a Python team can use the same cases. promptfoo's format is already known and documented, so promptfoo4j does not create another one.

Each file is validated against the JSON schema that promptfoo publishes. The Java API is small on purpose. What to test is in the file, and how to connect it to your application is in Java.

## Why not run the original

Calling the original tool from Java would give every feature at once. It would also need Node on each machine and in CI, and it would put a process between the test and your code.

With an engine in Java:

- a provider is a method, so a test can call your service directly;
- a breakpoint in that service works;
- the result is a Java object that you can use in other assertions;
- the build needs only Maven or Gradle.

## What you give up

A second engine has a cost. New features of promptfoo do not appear here automatically, and small differences between Java and JavaScript can change a result. Templates and regular expressions are the clearest examples.

promptfoo4j handles this in two ways. What it does not support is an [error]({=site.url('explanation/unsupported-features')}), and the differences that we know are listed in [Compatibility with promptfoo]({=site.url('reference/compatibility')}). Each build also compares the engine with recorded results of the original, so a new difference makes the build fail.

If you need red teaming, a web viewer or the complete set of assertions today, use the original promptfoo.
