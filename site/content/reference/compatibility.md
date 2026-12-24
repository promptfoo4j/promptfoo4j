---
title: Compatibility with promptfoo
description: What promptfoo4j supports from promptfoo, what it does not, and what can give a different result.
---

promptfoo4j reads promptfoo's config format. It implements part of it, and it is in early development.

> [!IMPORTANT]
> Each build compares promptfoo4j with recorded results of promptfoo 0.128.0, for a set of [conformance files](https://github.com/promptfoo4j/promptfoo4j/tree/main/promptfoo4j-core/src/test/resources/conformance). They cover the assertions, scoring, variables, files and templates, but not every file that you can write.

## Supported

| Feature | Limits |
|---|---|
| Prompts | Text and `txt`, `json` and `yaml` files. |
| Providers | [`openai:`, `anthropic:` and `ollama:`]({=site.url('reference/model-providers')}) for text, `echo`, `java:` and your own types. |
| Test cases | In the config file, or in YAML and JSON files. |
| Assertions | [15 types]({=site.url('reference/assertions')}), with `not-`. |
| Scoring | `weight`, `threshold`, `metric` and `assert-set`. |
| `defaultTest` | Variables, assertions, threshold, filters and options. |
| Variables | Lists, files and references to other variables. |
| `repeat`, and filters by prompt and provider | |

## Not supported

Using any of these is an error:

| Feature | Alternative today |
|---|---|
| Providers of other models, such as `google:` and `bedrock:` | [A `java:` provider]({=site.url('how-to/test-application-code')}) that calls the model |
| Images, tools, embeddings and audio in providers | A `java:` provider |
| Other assertions that use a model, such as `similar` and `factuality` | `llm-rubric`, or [a check in Java]({=site.url('how-to/add-checks-in-java')}) |
| `is-json`, `contains-json` | A check in Java |
| `javascript`, `python` and other scripts | A check in Java |
| `transform` | Change the output in the provider |
| Test cases in CSV | YAML or JSON |
| `scenarios` | One test case for each combination |

There is no cache or command line. Instead of promptfoo's web viewer, each `@PromptfooTest` writes an [HTML report]({=site.url('how-to/compare-in-a-report')}).

## Different on purpose

| Subject | promptfoo4j |
|---|---|
| Key that is not supported | Error, with its position in the file. |
| Prompt file without `file://` | Error that suggests the prefix. |
| Templates | Jinjava instead of Nunjucks. The [differences](#templates) are below. |
| `llm-rubric` without a judge | Error. promptfoo chooses a model. |
| Judge that does not answer with JSON | Error, also with `not-llm-rubric` and with a `threshold`. In promptfoo, the assertion fails. The same applies to JSON without `pass` and `score`. |
| Price of a model | Only from `inputCost` and `outputCost`. promptfoo has a table of prices. |
| `openai:<model>` | Always uses Chat Completions. promptfoo uses Responses for recent models. |
| `ollama:<model>` | Uses Ollama's chat API, which accepts conversations. promptfoo uses the one for completions. |
| Reasoning of a model | Never part of the output. promptfoo can add it. |
| `regex` | Java syntax. The [differences](#regular-expressions) are below. |
| `java:` providers | Exist only in promptfoo4j. |

### Templates

| Template | promptfoo4j | promptfoo |
|---|---|---|
| A list, such as `{{ tags }}` | `[a, b]` | `a,b` |
| An object, such as `{{ user }}` | `{name=Ana}` | `[object Object]` |
| An empty list in an `if` | False | True |
| `else` of a `for` | Ignored | Used when the list is empty |
| `for k, v in user` | Error. Use `user.items()`. | Works |
| `===` | Error. Use `==`. | Works |
| `truncate` | Keeps the space before `...` | Removes it |
| `urlencode` | A space becomes `+` | A space becomes `%20` |
| A field called `empty` | Error | Works |

### Regular expressions

| Pattern | promptfoo4j | promptfoo |
|---|---|---|
| `$` | Also matches before a line break at the end of the output | Only matches at the end |
| `\s` | Only ASCII spaces | Also others, such as the non-breaking space |
| `\b` next to a letter with an accent | Up to Java 18, the letter is part of a word | It is not |
| `[` and `&&` inside `[...]` | Special. Write `\[` and `\&&`. | Normal characters |
| `(?i)` and `a++` | Work | Invalid |
| `.` and an emoji | Matches the whole emoji | Matches half of it |

## Versions

| Software | Version |
|---|---|
| Java | 17 or later. Tested with 17, 21 and 25. |
| JUnit | 5.10 or later, and 6. Tested with 5.10.5 and 6.1.3. |
| promptfoo schema | Commit `48d7fa5`. |
| promptfoo in the recorded results | 0.128.0 |

The links to promptfoo's documentation open its current version, which can describe features that are newer than this commit.

promptfoo4j is an independent project and is not affiliated with promptfoo.
