# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Stack

Quarkus Roq, chosen by the user, for the documentation site. The library itself is Java 17+ and Maven.

## Users

Two audiences, with equal weight:

- **Java developers new to promptfoo.** They know JUnit and Maven, and want to test prompts or LLM-backed code from their existing test suite.
- **Developers who already use promptfoo.** They have a `promptfooconfig.yaml` from a Node or Python project and want to run it in Java. They need to know what is compatible and what differs.

## Product Purpose

promptfoo4j runs promptfoo configuration files as JUnit tests, in pure Java and without Node. Success means that one file serves Java, Node and Python teams, and that a passing test can be trusted.

## Positioning

It reads promptfoo's own format, and every combination of prompt, provider and test case is its own JUnit test. Anything the engine does not support is an error, never silently ignored.

## Operating Context

Used from an IDE, `mvn test` and CI. The documentation is read next to an editor, usually while writing a YAML file or a test class.

## Capabilities and Constraints

- Works today: `java:` and `echo` providers, OpenAI, Anthropic and Ollama models through LangChain4j, LangChain4j agents, 15 assertion types with `llm-rubric`, cost, weights, thresholds, `assert-set`, variable expansion, `repeat`, prompt and provider filters, parallel tests, HTML and JSON reports.
- Not available yet: `is-json`, `contains-json`, CSV test cases, cache. The documentation covers only what works today and lists these as unsupported.
- No release has been published. Each push to `main` publishes the snapshot `1.0.0-SNAPSHOT`.
- Each build compares the engine with recorded results of promptfoo 0.128.0. The known differences are listed, so the documentation must not claim identical results.
- Requires Java 17+ and JUnit 5.10+ or 6.
- The documentation follows Diátaxis: tutorials, how-to guides, reference and explanation. It is written in English.
- The site is published at https://promptfoo4j.github.io/promptfoo4j/ with GitHub Pages, from the `main` branch.

## Brand Commitments

- The name is `promptfoo4j`, in lowercase.
- The project is independent and not affiliated with promptfoo. It must not use promptfoo's logo or look like an official promptfoo site.
- The logo is a red panda in a teal hat with a cup of coffee, in `docs/images/promptfoo4j-logo.svg`. It is inspired by the mascot of promptfoo, with its own drawing and colors.

## Evidence on Hand

- Runnable examples in `promptfoo4j-examples`, and tests in `promptfoo4j-core` and `promptfoo4j`.
- No users, testimonials, benchmarks or download numbers exist. Do not invent them.

## Product Principles

1. Every example can be run as shown.
2. State limits as plainly as features.
3. Each page serves one need: learning, doing, looking up or understanding.
4. Familiar to a Java developer first; promptfoo terms are explained once and then used consistently.
