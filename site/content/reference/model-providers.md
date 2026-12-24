---
title: Model providers
description: Identifiers, options and environment variables of the OpenAI, Anthropic and Ollama providers.
---

These providers are in `promptfoo4j-langchain4j`, and call the models through [LangChain4j](https://docs.langchain4j.dev). [Use models]({=site.url('how-to/use-models')}) shows how to add them. promptfoo describes the options of [OpenAI](https://www.promptfoo.dev/docs/providers/openai/), [Anthropic](https://www.promptfoo.dev/docs/providers/anthropic/) and [Ollama](https://www.promptfoo.dev/docs/providers/ollama/). This page lists the ones that promptfoo4j supports.

## Identifiers

| Identifier | Calls |
|---|---|
| `openai:chat:<model>`, `openai:<model>` | Chat Completions. `openai:chat` takes the model from `config.model`. |
| `openai:responses:<model>` | Responses. |
| `anthropic:messages:<model>`, `anthropic:claude-<model>` | Messages. |
| `ollama:chat:<model>`, `ollama:completion:<model>`, `ollama:<model>` | Chat. |

Other types, such as `openai:embedding:` and `openai:image:`, are errors.

## Options for all models

| Option | Description |
|---|---|
| `inputCost`, `outputCost` | Price in US dollars per token. Declare both. Without them, the [cost]({=site.url('how-to/limit-cost-and-latency')}) is unknown. |
| `maxRetries` | Attempts after a failure. LangChain4j's default is 2. Not available in `openai:responses:`. |
| `temperature`, `top_p` | |

An option that is not on this page is an error, with its position in the file. Text can use `{{ env.NAME }}`, but no other variable.

## OpenAI

| Group | Options |
|---|---|
| Connection | `apiKey`, `apiKeyEnvar`, `apiKeyRequired`, `apiHost`, `apiBaseUrl`, `organization`, `headers` |
| Both APIs | `response_format`, `reasoning_effort`, `reasoning.effort`, `service_tier`, `store`, `parallel_tool_calls`, `prompt_cache_key`, `verbosity` |
| Only `chat` | `max_tokens`, `max_completion_tokens`, `presence_penalty`, `frequency_penalty`, `stop`, `seed`, `user`, `metadata`, `passthrough` |
| Only `responses` | `max_output_tokens`, `safety_identifier` |

As in promptfoo, the temperature is `0` and the limit is 1024 tokens unless you change them. Reasoning models, such as `o3` and `gpt-5`, get no default values.

## Anthropic

| Group | Options |
|---|---|
| Connection | `apiKey`, `apiKeyEnvar`, `apiBaseUrl`, `headers`, `beta` |
| Request | `max_tokens`, `top_k`, `stop_sequences`, `thinking`, `effort`, `metadata.user_id`, `service_tier`, `extra_body` |

`thinking` accepts `type`, `budget_tokens` and `display`. The temperature is `0` by default, except with `thinking`, with `top_p`, and in models that do not accept it, such as Claude 5. The limit is 1024 tokens, or 2048 if the model thinks. With `budget_tokens`, it is 1024 more than the budget.

## Ollama

`num_predict`, `num_ctx`, `num_keep`, `num_batch`, `num_gpu`, `main_gpu`, `num_thread`, `use_mmap`, `top_k`, `min_p`, `typical_p`, `seed`, `repeat_last_n`, `repeat_penalty`, `stop`, `think` as `true` or `false`, `format` as `json` or a JSON schema, and `keep_alive` in seconds.

There are no default values. The model decides.

## Environment variables

`env` in the config file can set or replace any of them.

| Variable | Description |
|---|---|
| `OPENAI_API_KEY`, `ANTHROPIC_API_KEY`, `OLLAMA_API_KEY` | Keys. Ollama's is optional. |
| `OPENAI_API_HOST`, `OPENAI_API_BASE_URL`, `OPENAI_BASE_URL`, `ANTHROPIC_BASE_URL`, `OLLAMA_BASE_URL` | Addresses. |
| `OPENAI_ORGANIZATION`, `OPENAI_TEMPERATURE`, `OPENAI_MAX_TOKENS`, `OPENAI_MAX_COMPLETION_TOKENS`, `OPENAI_TOP_P`, `OPENAI_PRESENCE_PENALTY`, `OPENAI_FREQUENCY_PENALTY` | Values for the options with the same name. |
| `ANTHROPIC_TEMPERATURE`, `ANTHROPIC_MAX_TOKENS` | The same, for Anthropic. |
| `REQUEST_TIMEOUT_MS` | Time limit of a call. The default is 300000. |

An API key is only read when the model is called. It never appears in error messages, even if the server repeats it.

## Prompts

A JSON list in which the items have `role` and `content` is a conversation. YAML that starts with `- role:` is one too. The roles are `system`, `developer`, `user` and `assistant`, and the content is a text or a list of `text` parts. Images, tools and other keys are errors. Any other prompt is one user message.

## Output

The output is the text of the answer, without the reasoning of the model. An answer without text, for example because it reached the limit of tokens, is an error.
