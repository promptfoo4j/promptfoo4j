package io.github.promptfoo4j.langchain4j;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.promptfoo4j.core.EvalResult;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ModelRequestsTest {

    @TempDir
    Path dir;

    @ParameterizedTest
    @CsvSource({
            "openai:chat:gpt-4o-mini, gpt-4o-mini",
            "openai:gpt-4o-mini, gpt-4o-mini",
            "'{id: openai:chat, config: {model: gpt-4o-mini}}', gpt-4o-mini",
            "openai:ft:gpt-4o-mini:acme::abc, ft:gpt-4o-mini:acme::abc",
            "openai:chat:ft:gpt-4o-mini:acme::abc, ft:gpt-4o-mini:acme::abc"
    })
    void callsOpenAi(String provider, String model) throws Exception {
        try (ModelServer server = new ModelServer(ModelServer.OPENAI)) {
            EvalResult result = server.runProvider(dir, provider);

            assertThat(result.output()).isEqualTo("Hi, Ana");
            assertThat(server.requests).singleElement().satisfies(request -> {
                assertThat(request.path()).isEqualTo("/v1/chat/completions");
                assertThat(request.header("Authorization")).isEqualTo("Bearer sk-openai-secret");
                assertThat(request.body()).isEqualTo(json("""
                        {"model": "%s", "messages": [{"role": "user", "content": "Say hi"}],
                         "temperature": 0.0, "max_tokens": 1024, "stream": false}""".formatted(model)));
            });
        }
    }

    @Test
    void sendsTheOptionsOfOpenAi() throws Exception {
        try (ModelServer server = new ModelServer(ModelServer.OPENAI)) {
            server.runProvider(dir, """
                    {id: openai:chat:gpt-4o-mini, config: {
                      apiKey: '{{ env.ANTHROPIC_API_KEY }}', organization: acme, headers: {X-Team: tests},
                      temperature: 0.5, max_tokens: 10, top_p: 0.9, frequency_penalty: 0.1, presence_penalty: 0.2,
                      seed: 7, stop: [END], user: ana, store: false, metadata: {a: b}, service_tier: flex,
                      parallel_tool_calls: false, prompt_cache_key: k, verbosity: low, showThinking: false,
                      passthrough: {top_a: 1},
                      response_format: {type: json_schema, json_schema: {name: n, strict: true, schema: {type: object}}}}}
                    """);

            assertThat(server.requests.get(0).header("Authorization")).isEqualTo("Bearer sk-ant-secret");
            assertThat(server.requests.get(0).header("OpenAI-Organization")).isEqualTo("acme");
            assertThat(server.requests.get(0).header("X-Team")).isEqualTo("tests");
            assertThat(server.body()).isEqualTo(json("""
                    {"model": "gpt-4o-mini", "messages": [{"role": "user", "content": "Say hi"}], "stream": false,
                     "temperature": 0.5, "max_tokens": 10, "top_p": 0.9, "frequency_penalty": 0.1,
                     "presence_penalty": 0.2, "seed": 7, "stop": ["END"], "user": "ana", "store": false,
                     "metadata": {"a": "b"}, "service_tier": "flex", "parallel_tool_calls": false,
                     "prompt_cache_key": "k", "verbosity": "low", "top_a": 1, "response_format": {"type": "json_schema",
                     "json_schema": {"name": "n", "strict": true, "schema": {"type": "object"}}}}"""));
        }
    }

    @Test
    void reasoningModelsOfOpenAiGetNoDefaultSampling() throws Exception {
        try (ModelServer server = new ModelServer(ModelServer.OPENAI)) {
            server.runProvider(
                    dir, "{id: openai:chat:gpt-5.1, config: {max_completion_tokens: 50, reasoning_effort: low}}");

            assertThat(server.body()).isEqualTo(json("""
                    {"model": "gpt-5.1", "messages": [{"role": "user", "content": "Say hi"}], "stream": false,
                     "max_completion_tokens": 50, "reasoning_effort": "low"}"""));
        }
    }

    @Test
    void callsTheResponsesApiOfOpenAi() throws Exception {
        try (ModelServer server = new ModelServer(ModelServer.RESPONSES)) {
            EvalResult result = server.runProvider(
                    dir, "{id: openai:responses:gpt-5.1, config: {max_output_tokens: 50, reasoning: {effort: low}}}");

            assertThat(result.output()).isEqualTo("Hi, Ana");
            assertThat(server.requests.get(0).path()).isEqualTo("/v1/responses");
            assertThat(server.requests.get(0).header("Authorization")).isEqualTo("Bearer sk-openai-secret");
            assertThat(server.body().path("model").asText()).isEqualTo("gpt-5.1");
            assertThat(server.body().path("max_output_tokens").asInt()).isEqualTo(50);
            assertThat(server.body().path("reasoning").path("effort").asText()).isEqualTo("low");
            assertThat(server.body().has("temperature")).isFalse();
        }
    }

    @ParameterizedTest
    @CsvSource({"anthropic:messages:claude-haiku-4-5", "anthropic:claude-haiku-4-5"})
    void callsAnthropic(String provider) throws Exception {
        try (ModelServer server = new ModelServer(ModelServer.ANTHROPIC)) {
            EvalResult result = server.runProvider(dir, provider);

            assertThat(result.output()).isEqualTo("Hi, Ana");
            assertThat(server.requests).singleElement().satisfies(request -> {
                assertThat(request.path()).isEqualTo("/v1/messages");
                assertThat(request.header("x-api-key")).isEqualTo("sk-ant-secret");
                assertThat(request.body()).isEqualTo(json("""
                        {"model": "claude-haiku-4-5", "max_tokens": 1024, "temperature": 0.0, "stream": false,
                         "messages": [{"role": "user", "content": [{"type": "text", "text": "Say hi"}]}]}"""));
            });
        }
    }

    @Test
    void sendsTheOptionsOfAnthropic() throws Exception {
        try (ModelServer server = new ModelServer(ModelServer.ANTHROPIC)) {
            server.runProvider(dir, """
                    {id: anthropic:messages:claude-sonnet-4-5, config: {
                      apiBaseUrl: '%s/proxy/', apiKeyEnvar: OPENAI_API_KEY, headers: {X-Team: tests}, beta: [b1, b2],
                      thinking: {type: enabled, budget_tokens: 2000}, stop_sequences: [END], top_k: 5,
                      metadata: {user_id: ana}, service_tier: auto, effort: low, extra_body: {other: 1}}}
                    """.formatted(server.url()));

            assertThat(server.requests.get(0).path()).isEqualTo("/proxy/v1/messages");
            assertThat(server.requests.get(0).header("x-api-key")).isEqualTo("sk-openai-secret");
            assertThat(server.requests.get(0).header("X-Team")).isEqualTo("tests");
            assertThat(server.requests.get(0).header("anthropic-beta")).isEqualTo("b1,b2");
            assertThat(server.body()).isEqualTo(json("""
                    {"model": "claude-sonnet-4-5", "max_tokens": 3024, "stream": false,
                     "messages": [{"role": "user", "content": [{"type": "text", "text": "Say hi"}]}],
                     "thinking": {"type": "enabled", "budget_tokens": 2000}, "stop_sequences": ["END"], "top_k": 5,
                     "metadata": {"user_id": "ana"}, "service_tier": "auto", "output_config": {"effort": "low"},
                     "other": 1}"""));
        }
    }

    @ParameterizedTest
    @CsvSource({
            "claude-opus-4-8, 1024", "claude-sonnet-5, 2048", "claude-opus-5-5, 2048", "claude-fable-5-2, 2048"
    })
    void recentClaudeModelsGetNoDefaultSampling(String model, int maxTokens) throws Exception {
        try (ModelServer server = new ModelServer(ModelServer.ANTHROPIC)) {
            server.runProvider(dir, "anthropic:messages:" + model);

            assertThat(server.body().has("temperature")).isFalse();
            assertThat(server.body().path("max_tokens").asInt()).isEqualTo(maxTokens);
        }
    }

    @ParameterizedTest
    @CsvSource({"ollama:chat:llama3.2:1b", "ollama:llama3.2:1b", "ollama:completion:llama3.2:1b"})
    void callsOllama(String provider) throws Exception {
        try (ModelServer server = new ModelServer(ModelServer.OLLAMA)) {
            EvalResult result = server.runProvider(dir, provider);

            assertThat(result.output()).isEqualTo("Hi, Ana");
            assertThat(server.requests).singleElement().satisfies(request -> {
                assertThat(request.path()).isEqualTo("/api/chat");
                assertThat(request.body().path("model").asText()).isEqualTo("llama3.2:1b");
                assertThat(request.body().path("stream").asBoolean()).isFalse();
                assertThat(request.body().path("messages"))
                        .isEqualTo(json("[{\"role\":\"user\",\"content\":\"Say hi\"}]"));
                // LangChain4j always sends "stop".
                assertThat(request.body().path("options")).isEqualTo(json("{\"stop\": []}"));
            });
        }
    }

    @Test
    void sendsTheOptionsOfOllama() throws Exception {
        try (ModelServer server = new ModelServer(ModelServer.OLLAMA)) {
            ModelServer.run(dir, server.env("OLLAMA_API_KEY: sk-ollama-secret") + """
                    prompts: [Say hi]
                    providers:
                      - id: ollama:chat:qwen3
                        config: {temperature: 0.3, num_predict: 9, num_ctx: 2048, top_k: 3, top_p: 0.5, min_p: 0.1,
                          typical_p: 0.7, seed: 4, repeat_last_n: 5, repeat_penalty: 1.1, stop: [END], num_keep: 1,
                          num_batch: 2, num_gpu: 1, main_gpu: 0, num_thread: 8, use_mmap: true, think: false,
                          keep_alive: 60, format: {type: object}}
                    """);

            assertThat(server.requests.get(0).header("Authorization")).isEqualTo("Bearer sk-ollama-secret");
            assertThat(server.body().path("options")).isEqualTo(
                    json("""
                    {"temperature": 0.3, "num_predict": 9, "num_ctx": 2048, "top_k": 3, "top_p": 0.5, "min_p": 0.1,
                     "typical_p": 0.7, "seed": 4, "repeat_last_n": 5, "repeat_penalty": 1.1, "stop": ["END"],
                     "num_keep": 1, "num_batch": 2, "num_gpu": 1, "main_gpu": 0, "num_thread": 8, "use_mmap": true}"""));
            assertThat(server.body().path("format")).isEqualTo(json("{\"type\": \"object\"}"));
            assertThat(server.body().path("think").asBoolean(true)).isFalse();
            assertThat(server.body().path("keep_alive").asInt()).isEqualTo(60);
        }
    }

    @Test
    void retriesAsConfigured() {
        try (ModelServer server = new ModelServer("{\"error\": \"overloaded\"}")) {
            server.status = 500;

            EvalResult result = server.runProvider(dir, "{id: openai:chat:m, config: {maxRetries: 0}}");

            assertThat(result.error().orElseThrow()).hasMessageContaining("overloaded");
            assertThat(server.requests).hasSize(1);
        }
    }

    private static JsonNode json(String text) throws Exception {
        return new ObjectMapper().readTree(text);
    }
}
