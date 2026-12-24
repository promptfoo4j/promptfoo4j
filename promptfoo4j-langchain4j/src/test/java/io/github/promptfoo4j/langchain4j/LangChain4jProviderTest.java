package io.github.promptfoo4j.langchain4j;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.EvalCase;
import io.github.promptfoo4j.core.EvalResult;
import io.github.promptfoo4j.core.EvalRunner;
import io.github.promptfoo4j.core.EvalSuite;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class LangChain4jProviderTest {

    @TempDir
    Path dir;

    private final ModelServer server = new ModelServer(ModelServer.OPENAI);

    @AfterEach
    void stopServer() {
        server.close();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            openai:embedding:text-embedding-3-small                                | providers[0]: "openai:embedding:text-embedding-3-small" is not supported
            openai:text-embedding-3-small                                          | openai:chat:<model>
            openai:image:gpt-image-1                                               | is not supported
            openai:chta:gpt-4o                                                     | is not supported
            anthropic:completion:claude-2.1                                        | anthropic:messages:<model>
            anthropic:opus                                                         | is not supported
            ollama:embeddings:nomic                                                | ollama:chat:<model>
            openai:chat                                                            | requires a model
            'ollama:'                                                              | requires a model
            'openai:chat:{{ env.PROMPTFOO4J_MISSING }}'                            | providers[0].id
            '{id: openai:chat:m, config: {tools: []}}'                             | providers[0].config.tools: "tools" is not supported
            '{id: openai:chat:m, config: {temprature: 1}}'                         | providers[0].config.temprature
            '{id: openai:chat:m, config: {temperature: hot}}'                      | providers[0].config.temperature: expected a number
            '{id: openai:chat:m, config: {max_tokens: 1.5}}'                       | providers[0].config.max_tokens: expected an integer
            '{id: openai:chat:m, config: {stop: 1}}'                               | providers[0].config.stop: expected a list
            '{id: openai:chat:m, config: {showThinking: true}}'                    | providers[0].config.showThinking
            '{id: openai:chat:m, config: {user: "{{ name }}"}}'                    | providers[0].config.user: only {{ env.NAME }}
            '{id: openai:chat:m, config: {reasoning: {effort: low, other: 1}}}'    | providers[0].config.reasoning.other
            '{id: openai:chat:m, config: {passthrough: {temperature: 1}}}'         | providers[0].config.passthrough.temperature
            '{id: openai:chat:m, config: {response_format: {type: xml}}}'          | providers[0].config.response_format.type
            '{id: openai:chat:m, config: {inputCost: 1}}'                          | providers[0].config: "inputCost" and "outputCost"
            '{id: openai:chat:m, config: {inputCost: -1, outputCost: 1}}'          | providers[0].config.inputCost
            '{id: anthropic:messages:m, config: {thinking: {type: enabled, x: 1}}}' | providers[0].config.thinking.x
            '{id: anthropic:messages:m, config: {metadata: {other: 1}}}'           | providers[0].config.metadata.other
            '{id: ollama:chat:m, config: {presence_penalty: 1}}'                   | providers[0].config.presence_penalty
            '{id: ollama:chat:m, config: {keep_alive: 5m}}'                        | providers[0].config.keep_alive: expected an integer
            """)
    void rejectsInvalidDeclarationsBeforeAnyCall(String provider, String message) {
        EvalSuite suite =
                ModelServer.load(dir, server.env("") + "prompts: [hi]\nproviders: [" + quoted(provider) + "]");

        assertThatThrownBy(() -> EvalRunner.create(suite, List.of()))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining(message);
        assertThat(server.requests).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"openai:chat:m, OPENAI_API_KEY", "openai:responses:m, OPENAI_API_KEY",
            "anthropic:messages:m, ANTHROPIC_API_KEY"})
    void aMissingKeyFailsOnlyWhenTheModelIsCalled(String provider, String variable) {
        EvalSuite suite = ModelServer.load(dir, server.env("").replaceAll("sk-\\S+", "''")
                + "prompts: [hi]\nproviders: ['" + provider + "']\ntests: [{}, {providerOutput: recorded}]");
        EvalRunner runner = EvalRunner.create(suite, List.of());

        assertThat(runner.run(suite.cases().get(0)).error().orElseThrow()).hasMessageContaining(variable);
        assertThat(runner.run(suite.cases().get(1)).passed()).isTrue();
        assertThat(server.requests).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"apiKeyEnvar: PROMPTFOO4J_MISSING", "apiKey: '{{ env.PROMPTFOO4J_MISSING }}'"})
    void aMissingKeyNamesTheDeclaredVariable(String option) {
        EvalResult result = server.runProvider(dir, "{id: openai:chat:m, config: {" + option + "}}");

        assertThat(result.error().orElseThrow()).hasMessageContaining("PROMPTFOO4J_MISSING");
        assertThat(server.requests).isEmpty();
    }

    @Test
    void aCompatibleServerMayNeedNoKey() {
        ModelServer.run(dir, server.env("").replace("sk-openai-secret", "''")
                + "prompts: [hi]\nproviders: [{id: openai:chat:m, config: {apiKeyRequired: false}}]");

        assertThat(server.requests).singleElement()
                .satisfies(request -> assertThat(request.header("Authorization")).isNull());
    }

    @ParameterizedTest
    @CsvSource({"openai:chat:m, sk-openai-secret", "openai:responses:m, sk-openai-secret",
            "anthropic:messages:m, sk-ant-secret"})
    void neverShowsAKeyThatTheServerRepeats(String provider, String key) {
        server.status = 401;
        server.answer = request -> "{\"error\": \"Incorrect API key: " + key + "\"}";

        EvalResult result = server.runProvider(dir, provider);

        StringWriter trace = new StringWriter();
        result.error().orElseThrow().printStackTrace(new PrintWriter(trace));
        assertThat(trace.toString()).contains("Incorrect API key: ***").doesNotContain(key);
        assertThat(result.evalCase().provider().toString()).doesNotContain(key);
    }

    @Test
    void configurationErrorsDoNotShowAKey() {
        EvalSuite suite = ModelServer.load(dir, server.env("")
                + "prompts: [hi]\nproviders: [{id: openai:chat:m, config: {apiKey: sk-inline-secret, foo: sk-inline-secret}}]");

        assertThatThrownBy(() -> EvalRunner.create(suite, List.of()))
                .hasMessageContaining("config.foo")
                .hasMessageNotContaining("sk-inline-secret");
    }

    @Test
    void sendsChatPromptsAsMessages() {
        ModelServer.run(dir, server.env("") + """
                prompts:
                  - '[{"role": "system", "content": "Be {{ tone }}"}, {"role": "user", "content": "Hi"}]'
                providers: [openai:chat:m]
                tests: [{vars: {tone: "\\"kind\\""}}]
                """);

        assertThat(server.body().path("messages").toString())
                .isEqualTo(
                        "[{\"role\":\"system\",\"content\":\"Be \\\"kind\\\"\"},{\"role\":\"user\",\"content\":\"Hi\"}]");
    }

    @Test
    void calculatesTheCostFromTheTokens() {
        List<EvalResult> results = ModelServer.run(dir, server.env("") + """
                prompts: [hi]
                providers:
                  - {id: openai:chat:m, config: {inputCost: 0.00001, outputCost: 0.0001}}
                  - {id: openai:chat:m, label: unknown price}
                tests: [{assert: [{type: cost, threshold: 0.003}]}]
                """);

        assertThat(results.get(0).cost()).hasValue(100 * 0.00001 + 20 * 0.0001);
        assertThat(results.get(0).passed()).isTrue();
        assertThat(results.get(1).error().orElseThrow()).hasMessageContaining("reports its cost");
    }

    @Test
    void aModelCanBeTheJudge() {
        server.answer = request -> request.body().path("model").asText().equals("judge")
                ? ModelServer.OPENAI.replace("Hi, Ana",
                        "{\\\"pass\\\": true, \\\"score\\\": 0.8, \\\"reason\\\": \\\"ok\\\"}")
                : ModelServer.OPENAI;

        EvalResult result = ModelServer.run(dir, server.env("") + """
                prompts: [Say hi]
                providers: [openai:chat:m]
                defaultTest: {options: {provider: openai:chat:judge}}
                tests: [{assert: [{type: llm-rubric, value: is a greeting}]}]
                """).get(0);

        assertThat(result.passed()).isTrue();
        assertThat(result.score()).isEqualTo(0.8);
        assertThat(server.body().path("messages")).hasSize(2);
        assertThat(server.body().path("messages").get(1).path("content").asText())
                .isEqualTo("<Output>\nHi, Ana\n</Output>\n<Rubric>\nis a greeting\n</Rubric>");
    }

    @Test
    void supportsParallelCalls() throws Exception {
        int calls = 8;
        CyclicBarrier allRunning = new CyclicBarrier(calls);
        server.answer = request -> {
            try {
                allRunning.await(20, TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            return ModelServer.OPENAI.replace("Hi, Ana", request.body().at("/messages/0/content").asText());
        };
        String values = String.join(", ", IntStream.range(0, calls).mapToObj(i -> "n" + i).toList());
        EvalSuite suite = ModelServer.load(dir, server.env("") + "prompts: ['{{ n }}']\nproviders: [openai:chat:m]\n"
                + "tests: [{vars: {n: [" + values + "]}, assert: [{type: equals, value: '{{ n }}'}]}]");
        EvalRunner runner = EvalRunner.create(suite, List.of());

        ExecutorService threads = Executors.newFixedThreadPool(calls);
        try {
            List<Future<EvalResult>> results = suite.cases().stream()
                    .map((EvalCase evalCase) -> threads.submit(() -> runner.run(evalCase)))
                    .toList();
            for (Future<EvalResult> result : results) {
                result.get().assertPassed();
            }
        } finally {
            threads.shutdownNow();
        }
        assertThat(server.requests).hasSize(calls);
    }

    private static String quoted(String provider) {
        return provider.startsWith("{") ? provider : "'" + provider + "'";
    }
}
