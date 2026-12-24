---
title: Configuration file
description: Every key that promptfoo4j reads from a promptfoo config file.
---

The file is YAML. It is checked against promptfoo's official JSON schema, and then against the keys on this page. A key that is not listed here is an error, except for the three under [Ignored keys](#ignored-keys).

## Root keys

| Key | Type | Description |
|---|---|---|
| `prompts` | text or list | Required. See [Prompts](#prompts). |
| `providers` | text or list | Required. See [Providers](#providers). |
| `tests` | path or list | Test cases, or `file://` paths to them. Without it, each prompt and provider runs once, with `defaultTest`. |
| `defaultTest` | object or path | Values for every test case. |
| `env` | object | Values for `env` in templates. They replace environment variables with the same name. |
| `description` | text | Not used in results. |
| `tags`, `metadata` | object | Accepted, without effect. |

## Ignored keys

`outputPath`, `sharing` and `writeLatestResults` have no effect. Each one logs a warning.

## Prompts

An item of `prompts` is a text, a `file://` path or an object:

| Key | Description |
|---|---|
| `id` | Prompt text or `file://` path, if there is no `raw`. It can be used in filters. |
| `raw` | Prompt text or `file://` path. |
| `label` | Name in results and filters. By default, the text or the file path. |

One of `id` and `raw` is required. The object form of the whole `prompts` key is not supported.

| Prompt file | How it is read |
|---|---|
| `.txt` | One prompt, or several separated by lines with `---`. |
| `.json` | One prompt. Variables are replaced inside each string. |
| `.yaml`, `.yml` | One prompt, converted to JSON. |

## Providers

An item of `providers` is an identifier or an object:

| Key | Description |
|---|---|
| `id` | Required. Identifier of the provider. |
| `label` | Name in results and filters. By default, the last part of the identifier. |
| `config` | Options for the provider. |

| Identifier | Description |
|---|---|
| `echo` | Returns the prompt. |
| `java:<name>` | Calls the `@PromptfooProvider("<name>")` method. Does not accept `config`. |
| Others | Any identifier supported by a [`ProviderFactory`]({=site.url('how-to/add-a-provider-type')}). |

## Test cases

| Key | Type | Description |
|---|---|---|
| `description` | text | Name in results. |
| `vars` | object | Variables. A list of texts creates one test for each item. See [Templates and files]({=site.url('reference/templates-and-files')}). |
| `assert` | list | See [Assertions]({=site.url('reference/assertions')}). Without assertions, the test passes if the provider answers. |
| `threshold` | number | Lowest score to pass. Replaces the rule that every assertion must pass. |
| `prompts` | list | Prompts to use. See [Filters](#filters). |
| `providers` | list | Providers to use. See [Filters](#filters). |
| `providerOutput` | any | Output to check, instead of calling the provider. |
| `options` | object | See [Options](#options). |
| `metadata` | object | Accepted, without effect. |

`defaultTest` accepts the same keys, except `description` and `providerOutput`.

| Key in `defaultTest` | How it combines with a test case |
|---|---|
| `vars` | Merged. The test case wins. |
| `assert` | Added before the assertions of the test case. |
| `threshold`, `prompts`, `providers` | Used if the test case does not set them. |
| `options` | Each option is used if the test case does not set it, except `disableDefaultAsserts`. |

## Options

| Key | Default | Description |
|---|---|---|
| `repeat` | `1` | Number of times to run each combination. |
| `disableVarExpansion` | `false` | Treats a list of texts, or a path to several files, as one value. |
| `disableDefaultAsserts` | `false` | Leaves out the assertions of `defaultTest`. Only has effect in a test case. |

## Filters

An item of `prompts` or `providers` in a test case matches an identifier or label when it is:

| Form | Example | Matches |
|---|---|---|
| The same text | `java:router` | `java:router` |
| A prefix before `:` | `java` | `java:router`, `java:summarizer` |
| The start, followed by `*` | `first*` | `first sentence`, `first words` |
