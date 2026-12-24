---
title: Templates and files
description: How variables are expanded, how templates are rendered and which files can be loaded.
---

## Variables

| Value in `vars` | Result |
|---|---|
| Text, number, boolean or object | One value. |
| List whose first item is a text | One test for each item. |
| Any other list | One value, the whole list. |
| `file://` path | The content of the file. |
| `file://` path with a pattern | One test for each file, in alphabetical order. |

If more than one variable has several values, every combination is tested. Set `disableVarExpansion` to keep a list as one value.

A variable can refer to another one as `{{ name }}`.

## Templates

Templates use the syntax of Jinja, processed by [Jinjava](https://github.com/HubSpot/jinjava). They are accepted in prompts, and in `value` and `metric` of assertions.

```text
{% if language != "English" %}Answer in {{ language }}.{% endif %}
Question: {{ question | trim }}
```

- `env` gives access to environment variables: `{{ env.REGION }}`.
- A variable that does not exist becomes an empty text.
- A template with a tag that is not closed is used as it is, without replacing anything.
- Template syntax inside the output of a provider is never executed.
- In a prompt that is valid JSON, each string is rendered separately, and the result is formatted with two spaces.

## File paths

A path starts with `file://` and is relative to the directory of the config file. This is also true for paths inside a file of test cases.

Patterns accept `*`, `**`, `?`, `[abc]` and `{a,b}`. A pattern that matches no file is an error.

| Where | Extensions |
|---|---|
| `prompts` | `txt`, `json`, `yaml`, `yml` |
| `tests`, `defaultTest` | `yaml`, `yml`, `json` |
| `vars` | `txt`, `md`, `json`, `csv`, `html`, `xml`, `yaml`, `yml` |
| `value` of an assertion | `txt`, `json`, `yaml`, `yml` |

`defaultTest` does not accept patterns. A CSV file in `vars` is loaded as text, not as test cases.
