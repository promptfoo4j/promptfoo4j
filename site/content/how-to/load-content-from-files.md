---
title: Load content from files
description: Keep prompts, variables and test cases in separate files and load them with file paths.
---

Start a value with `file://` to read it from a file. Paths are relative to the config file, and you can use patterns such as `file://prompts/*.txt`.

<p class="file">src/test/resources/files/promptfooconfig.yaml</p>

```yaml
prompts:
  - file://prompts/*.txt
  - file://prompts/chat.json
providers:
  - echo
tests:
  - file://cases/*.yaml
```

## Prompts

A text file can hold more than one prompt, separated by a line with `---`:

<p class="file">src/test/resources/files/prompts/summarize.txt</p>

```text
Summarize this ticket: {{ ticket }}
---
Summarize this ticket in one sentence: {{ ticket }}
```

Use JSON or YAML for a conversation. The variables are replaced inside each string, so quotes in a ticket do not break the JSON:

<p class="file">src/test/resources/files/prompts/chat.json</p>

```json
[
  { "role": "system", "content": "You summarize support tickets." },
  { "role": "user", "content": "{{ ticket }}" }
]
```

## Test cases

A file with test cases contains a list, with the same keys as `tests`. YAML and JSON are supported:

<p class="file">src/test/resources/files/cases/delivery.yaml</p>

```yaml
- description: long ticket
  vars:
    ticket: file://tickets/late-delivery.txt
  assert:
    - type: contains
      value: ten days late
```

## Variables

The ticket above comes from a text file. Paths in a file of test cases are also relative to the **config file**, not to the file of test cases:

<p class="file">src/test/resources/files/tickets/late-delivery.txt</p>

```text
My order is ten days late and nobody answers my emails.
```

With a pattern, each file becomes a separate value, and so a separate test:

```yaml
vars:
  ticket: file://tickets/*.txt
```

## Expected values

An assertion can also read its value from a `.txt`, `.json`, `.yaml` or `.yml` file:

```yaml
assert:
  - type: equals
    value: file://expected/answer.txt
```

See [Templates and files]({=site.url('reference/templates-and-files')}) for the supported extensions.
