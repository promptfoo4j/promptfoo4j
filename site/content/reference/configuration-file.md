---
title: Configuration file
description: The keys that promptfoo4j reads from a promptfoo config file, and where each one is documented.
---

The format belongs to promptfoo, and its [configuration reference](https://www.promptfoo.dev/docs/configuration/reference/) describes each key. This page lists the keys that promptfoo4j supports, and what is particular to them here.

The file is YAML. It is checked against promptfoo's official JSON schema, and then against the keys on this page. A key that is not listed here is an error, except for the three under [Ignored keys](#ignored-keys).

## Root keys

promptfoo's reference: [Config](https://www.promptfoo.dev/docs/configuration/reference/#config).

| Key | In promptfoo4j |
|---|---|
| `prompts` | Required. A text or a list. See [Prompts](#prompts). |
| `providers` | Required. `targets` is not supported. See [Providers](#providers). |
| `tests` | A list of test cases, or `file://` paths to them. Without it, each combination runs with `defaultTest`. |
| `defaultTest` | An object or a path. See [Default values](#default-values). |
| `env` | Values for `env` in templates, and for the variables that providers read. |
| `description` | Accepted. Not used in results. |
| `tags`, `metadata` | Accepted, without effect. |

## Ignored keys

`outputPath`, `sharing` and `writeLatestResults` have no effect. Each one logs a warning.

## Prompts

promptfoo's guide: [Prompts](https://www.promptfoo.dev/docs/configuration/prompts/).

An item of `prompts` is a text, a `file://` path or an object with `id`, `raw` and `label`. One of `id` and `raw` is required. The object form of the whole `prompts` key is not supported.

[Templates and files]({=site.url('reference/templates-and-files')}) lists the file formats.

## Providers

An item of `providers` is an identifier, or an object with `id`, `label` and `config`. Only these identifiers exist:

| Identifier | Description |
|---|---|
| [`echo`](https://www.promptfoo.dev/docs/providers/echo/) | Returns the prompt. |
| `java:<name>` | Calls the `@PromptfooProvider("<name>")` [method or field]({=site.url('reference/junit-annotations')}#promptfooprovider). Only fields can accept `config`. |
| `openai:`, `anthropic:`, `ollama:` | Call a model. See [Model providers]({=site.url('reference/model-providers')}). |
| Others | Any identifier supported by a [`ProviderFactory`]({=site.url('how-to/add-a-provider-type')}). |

Identifiers, labels and `config` can use `{{ env.NAME }}`.

Without a `label`, results show the last part of the identifier.

## Test cases

promptfoo's reference: [Test Case](https://www.promptfoo.dev/docs/configuration/reference/#test-case).

| Key | In promptfoo4j |
|---|---|
| `description` | Part of the [name of the test]({=site.url('reference/junit-annotations')}#test-names). |
| `vars` | An object. A [list of texts](https://www.promptfoo.dev/docs/configuration/guide/#multiple-variables-in-a-single-test-case) creates one JUnit test for each item. |
| `assert` | See [Assertions]({=site.url('reference/assertions')}). Without assertions, the test passes if the provider answers. |
| `threshold` | See [How scoring works]({=site.url('explanation/how-scoring-works')}). |
| `prompts`, `providers` | See [Filters](#filters). |
| `providerOutput` | Output to check, instead of calling the provider. |
| `options` | Only `repeat`, `disableVarExpansion`, `disableDefaultAsserts`, and `provider` and `rubricPrompt` for [`llm-rubric`]({=site.url('reference/assertions')}#llm-rubric). |
| `metadata` | Accepted, without effect. |

With `repeat`, each repetition is a separate JUnit test, and all of them must pass.

## Default values

promptfoo's guide: [Default test cases](https://www.promptfoo.dev/docs/configuration/guide/#default-test-cases).

`defaultTest` accepts the keys of a test case, except `description` and `providerOutput`. `disableDefaultAsserts` only has effect in a test case.

## Filters

promptfoo's guide: filters by [prompt](https://www.promptfoo.dev/docs/configuration/test-cases/#filtering-tests-by-prompt) and by [provider](https://www.promptfoo.dev/docs/configuration/test-cases/#filtering-tests-by-provider).

Labels, identifiers, prefixes such as `java` for `java:router`, and patterns that end with `*` are supported. An item that matches nothing is an error, also in `defaultTest`. An empty list leaves the test case out. If no test case is left, JUnit reports an error.
