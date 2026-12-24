---
title: Templates and files
description: What promptfoo4j supports in variables, templates and file paths.
---

## Variables

promptfoo's guide explains [lists of values](https://www.promptfoo.dev/docs/configuration/guide/#multiple-variables-in-a-single-test-case), [variables from files](https://www.promptfoo.dev/docs/configuration/guide/#import-vars-from-separate-files) and [variables that use others](https://www.promptfoo.dev/docs/configuration/guide/#variable-composition). In promptfoo4j:

- each value of a list, and each file that matches a pattern, is a separate JUnit test;
- a list is expanded only if its first item is a text. Any other list is one value;
- `disableVarExpansion` keeps a list, or a path to several files, as one value;
- `vars` must be an object. A path to a file with all the variables is not supported.

## Templates

promptfoo uses [Nunjucks](https://www.promptfoo.dev/docs/configuration/guide/#using-nunjucks-templates). promptfoo4j uses [Jinjava](https://github.com/HubSpot/jinjava), which has a similar syntax, but some filters differ. Templates are accepted in prompts, and in `value`, `metric` and `rubricPrompt` of assertions.

- [`env`](https://www.promptfoo.dev/docs/configuration/guide/#accessing-environment-variables) gives access to environment variables.
- A variable that does not exist becomes an empty text.
- `dump` writes a value as JSON, as in Nunjucks: `{{ order | dump }}`, or `{{ order | dump(2) }}` with indentation. A variable that does not exist becomes `null`.
- A filter that does not exist is an error.
- A list without a filter becomes `[a, b]`. In Nunjucks, it becomes `a,b`.
- A template with a tag that is not closed is used as it is, without replacing anything.
- Template syntax inside the output of a provider is never executed.
- In a prompt that is valid JSON, each string is rendered separately, and the result is formatted with two spaces.

To replace Jinjava, implement [`TemplateEngine`]({=site.url('reference/java-api')}#templateengine).

## File paths

A path starts with `file://` and is relative to the directory of the config file. This is also true for paths inside a file of test cases.

Patterns accept `*`, `**`, `?`, `[abc]` and `{a,b}`. A pattern that matches no file is an error.

| Where | Extensions | promptfoo's guide |
|---|---|---|
| `prompts` | `txt`, `json`, `yaml`, `yml` | [File-based prompts](https://www.promptfoo.dev/docs/configuration/prompts/#file-based-prompts) |
| `tests`, `defaultTest` | `yaml`, `yml`, `json` | [External test files](https://www.promptfoo.dev/docs/configuration/test-cases/#external-test-files) |
| `vars` | `txt`, `md`, `json`, `csv`, `html`, `xml`, `yaml`, `yml` | [Import vars](https://www.promptfoo.dev/docs/configuration/guide/#import-vars-from-separate-files) |
| `rubricPrompt` | `txt`, `md`, `json`, `yaml`, `yml` | |
| `value` of an assertion | `txt`, `json`, `yaml`, `yml` | [Raw files](https://www.promptfoo.dev/docs/configuration/expected-outputs/#raw-files) |

`defaultTest` does not accept patterns. A CSV file in `vars` is loaded as text, not as test cases.
