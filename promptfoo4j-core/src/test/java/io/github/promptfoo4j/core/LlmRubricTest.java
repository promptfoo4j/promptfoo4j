package io.github.promptfoo4j.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class LlmRubricTest {

    @TempDir
    Path dir;

    private final FakeJudge judge = new FakeJudge();

    @Test
    void sendsTheDefaultPromptOfPromptfooToTheJudge() {
        EvalResult result = grade("{\"reason\": \"polite\", \"pass\": true, \"score\": 0.9}", "");

        AssertionResult assertion = result.assertions().get(0);
        assertThat(assertion.passed()).isTrue();
        assertThat(assertion.score()).isEqualTo(0.9);
        assertThat(assertion.reason()).isEqualTo("polite");
        assertThat(assertion.expected()).contains("\"is polite to Ana\"");
        assertThat(judge.requests).singleElement().satisfies(request -> {
            assertThat(request.prompt())
                    .startsWith(
                            "[{\"role\":\"system\",\"content\":\"You are grading output according to a user-specified"
                                    + " rubric.")
                    .endsWith("{\"role\":\"user\",\"content\":\"<Output>\\nHello, Ana\\n</Output>\\n<Rubric>\\n"
                            + "is polite to Ana\\n</Rubric>\"}]");
        });
    }

    // Expected values follow src/matchers/rubric.ts of promptfoo.
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            {"pass": true, "score": 1, "reason": "r"}     |                | true  | 1    | r
            {"pass": false, "score": 0, "reason": "r"}    |                | false | 0    | r
            {"pass": true}                                |                | true  | 1    | Grading passed
            {"pass": false}                               |                | false | 0    | Grading failed
            {"pass": "yes", "score": "0.7"}               |                | true  | 0.7  | Grading passed
            {"pass": "No"}                                |                | false | 0    | Grading failed
            {"pass": 1}                                   |                | true  | 1    | Grading passed
            {"score": 0.4}                                |                | true  | 0.4  | Grading passed
            {"score": 0}                                  |                | false | 0    | Grading failed
            {"score": 0.4}                                | threshold: 0.5 | false | 0.4  | Score 0.4 below threshold 0.5
            {"pass": true, "score": 0.4}                  | threshold: 0.5 | false | 0.4  | Score 0.4 below threshold 0.5
            {"pass": false, "score": 0.9}                 | threshold: 0.5 | false | 0.9  | Grading failed
            {"pass": true, "score": 0.5}                  | threshold: 0.5 | true  | 0.5  | Grading passed
            Sure! ```json {"pass": true, "reason": "r"}``` |               | true  | 1    | r
            {'pass': true, 'score': 0.8                   |                | true  | 0.8  | Grading passed
            """)
    void readsTheVerdict(String answer, String options, boolean passed, double score, String reason) {
        AssertionResult assertion = grade(answer, options == null ? "" : ", " + options).assertions().get(0);

        assertThat(assertion.passed()).isEqualTo(passed);
        assertThat(assertion.score()).isEqualTo(score);
        assertThat(assertion.reason()).isEqualTo(reason);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            {"pass": true, "score": 1}    | false | 0
            {"pass": false, "score": 0.2} | true  | 0.8
            {"pass": false, "score": 3}   | true  | 0
            """)
    void invertsTheVerdict(String answer, boolean passed, double score) {
        judge.answer = answer;
        AssertionResult assertion = run("""
                prompts: [hi]
                providers: [echo]
                tests: [{assert: [{type: not-llm-rubric, value: rude, provider: judge:a}]}]
                """).assertions().get(0);

        assertThat(assertion.type()).isEqualTo("not-llm-rubric");
        assertThat(assertion.passed()).isEqualTo(passed);
        assertThat(assertion.score()).isEqualTo(score);
    }

    @ParameterizedTest
    @ValueSource(strings = {"The answer is fine", "", "I thought {hard}. {\"pass\": true}", "[true]",
            "{\"reason\": \"no verdict\"}", "{\"score\": \"high\"}"})
    void anUnreadableAnswerIsAnExecutionError(String answer) {
        for (String type : List.of("llm-rubric", "not-llm-rubric")) {
            judge.answer = answer;
            EvalResult result = run("""
                    prompts: [hi]
                    providers: [echo]
                    tests: [{threshold: 0, assert: [{type: %s, value: x, provider: judge:a}]}]
                    """.formatted(type));

            assertThat(result.hasError()).isTrue();
            assertThat(result.error().orElseThrow()).hasMessageContaining("judge:a").hasMessageContaining("llm-rubric");
        }
    }

    @Test
    void aJudgeFailureIsAnExecutionError() {
        judge.failure = new IOException("service unavailable");

        EvalResult result = grade(null, "");

        assertThat(result.error().orElseThrow())
                .hasMessageContaining("judge:a")
                .hasMessageContaining("service unavailable")
                .hasCause(judge.failure);
    }

    @Test
    void weightsTheVerdictWithOtherAssertions() {
        judge.answer = "{\"pass\": false, \"score\": 0}";

        EvalResult result = run("""
                prompts: [hi]
                providers: [echo]
                tests:
                  - threshold: 0.7
                    assert:
                      - {type: contains, value: hi, weight: 3}
                      - type: assert-set
                        assert: [{type: llm-rubric, value: x, provider: judge:a, metric: tone}]
                """);

        assertThat(result.score()).isEqualTo(0.75);
        assertThat(result.passed()).isTrue();
        assertThat(result.assertions().get(1).children().get(0).metric()).contains("tone");
    }

    @Test
    void choosesTheJudgeFromTheAssertionThenTheCaseThenTheDefault() {
        List<EvalResult> results = Suites.run(dir, """
                prompts: [hi]
                providers: [echo]
                defaultTest:
                  options: {provider: judge:default}
                  assert: [{type: llm-rubric, value: x}]
                tests:
                  - {}
                  - options: {provider: {id: judge:case, config: {a: 1}}}
                  - options: {provider: judge:case, disableDefaultAsserts: true}
                    assert: [{type: llm-rubric, value: x, provider: judge:assertion}]
                """, judge);

        assertThat(results).allMatch(EvalResult::passed);
        assertThat(judge.called).containsExactly("judge:default", "judge:case", "judge:assertion");
        assertThat(judge.created).filteredOn(spec -> spec.id().equals("judge:case"))
                .first()
                .satisfies(spec -> {
                    assertThat(spec.config()).containsEntry("a", 1);
                    assertThat(spec.path()).isEqualTo("tests[1].options.provider");
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {"judge:shared", "my judge"})
    void aJudgeCanBeADeclaredProvider(String reference) {
        Suites.run(dir, """
                prompts: [hi]
                providers: [{id: judge:shared, label: my judge, config: {a: 1}}]
                tests: [{providerOutput: x, assert: [{type: llm-rubric, value: x, provider: %s}]}]
                """.formatted(reference), judge);

        assertThat(judge.created).singleElement().satisfies(spec -> assertThat(spec.config()).containsEntry("a", 1));
        assertThat(judge.called).containsExactly("judge:shared");
    }

    @Test
    void aMissingJudgeIsAConfigurationError() {
        assertThatThrownBy(() -> Suites.load(dir, """
                prompts: [hi]
                providers: [echo]
                tests: [{assert: [{type: assert-set, assert: [{type: llm-rubric, value: x}]}]}]
                """))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("tests[0].assert[0].assert[0]")
                .hasMessageContaining("requires a judge");
    }

    @Test
    void anUnknownJudgeIsReportedBeforeAnyCall() {
        EvalSuite suite = Suites.load(dir, """
                prompts: [hi]
                providers: [judge:a]
                tests: [{assert: [{type: llm-rubric, value: x, provider: other}]}]
                """);

        assertThatThrownBy(() -> EvalRunner.create(suite, List.of(judge)))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("tests[0].assert[0].provider")
                .hasMessageContaining("\"other\"");
        assertThat(judge.requests).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            'Output: {{ output }}, rubric: {{ rubric }}, name: {{ name }}'                       | Output: Hello, Ana, rubric: x, name: Ana
            [{role: user, content: 'Is "{{ output }}" ok?'}]                                     | [{"role":"user","content":"Is \\"Hello, Ana\\" ok?"}]
            file://rubric.txt                                                                    | From file: Hello, Ana
            file://rubric.json                                                                   | [{"role":"user","content":"Hello, Ana"}]
            """)
    void usesACustomPrompt(String prompt, String expected) {
        Suites.write(dir, "rubric.txt", "From file: {{ output }}");
        Suites.write(dir, "rubric.json", "[{\"role\": \"user\", \"content\": \"{{ output }}\"}]");

        run("""
                prompts: ['Hello, {{ name }}']
                providers: [echo]
                defaultTest: {options: {provider: judge:a, rubricPrompt: ignored}}
                tests:
                  - vars: {name: Ana}
                    options: {rubricPrompt: %s}
                    assert: [{type: llm-rubric, value: x}]
                """.formatted(prompt));

        assertThat(judge.requests).singleElement()
                .satisfies(request -> assertThat(request.prompt()).isEqualTo(expected));
    }

    @Test
    void thePromptOfTheAssertionHasPriority() {
        run("""
                prompts: [hi]
                providers: [echo]
                tests:
                  - options: {provider: judge:a, rubricPrompt: from case}
                    assert: [{type: llm-rubric, value: x, rubricPrompt: from assertion}]
                """);

        assertThat(judge.requests.get(0).prompt()).isEqualTo("from assertion");
    }

    @Test
    void objectsReachTheJudgeAsJson() {
        run("""
                prompts: [hi]
                providers: [echo]
                tests:
                  - vars: {expected: {total: 5}}
                    providerOutput: '{"total":  5, "note": "{{ expected }}"}'
                    options: {provider: judge:a, rubricPrompt: '{{ output }} {{ expected }} {{ rubric }}'}
                    assert: [{type: llm-rubric, value: {must: match}}]
                """);

        assertThat(judge.requests.get(0).prompt())
                .isEqualTo("{\"total\":5,\"note\":\"{{ expected }}\"} {\"total\":5} {\"must\":\"match\"}");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            tests: [{assert: [{type: contains, value: a, provider: echo}]}]                         | tests[0].assert[0].provider
            tests: [{assert: [{type: contains, value: a, rubricPrompt: a}]}]                        | tests[0].assert[0].rubricPrompt
            tests: [{assert: [{type: llm-rubric, value: a, provider: {text: echo}}]}]               | tests[0].assert[0].provider.text
            tests: [{assert: [{type: llm-rubric, value: a, provider: echo, rubricPrompt: file://a.js}]}] | tests[0].assert[0].rubricPrompt
            """)
    void rejectsUnsupportedOptions(String tests, String path) {
        assertThatThrownBy(() -> Suites.load(dir, "prompts: [hi]\nproviders: [echo]\n" + tests))
                .isInstanceOf(ConfigException.class)
                .hasMessageStartingWith(path + ":")
                .hasMessageContaining("not supported by the Java engine");
    }

    private EvalResult grade(String answer, String options) {
        judge.answer = answer;
        return run("""
                prompts: ['Hello, {{ name }}']
                providers: [echo]
                tests:
                  - vars: {name: Ana}
                    assert: [{type: llm-rubric, value: 'is polite to {{ name }}', provider: judge:a%s}]
                """.formatted(options));
    }

    private EvalResult run(String yaml) {
        return Suites.run(dir, yaml, judge).get(0);
    }

    private static final class FakeJudge implements ProviderFactory {

        final List<ProviderSpec> created = new CopyOnWriteArrayList<>();
        final List<String> called = new CopyOnWriteArrayList<>();
        final List<ProviderRequest> requests = new CopyOnWriteArrayList<>();
        String answer = "{\"pass\": true}";
        Exception failure;

        @Override
        public boolean supports(ProviderSpec spec) {
            return spec.id().startsWith("judge:");
        }

        @Override
        public Provider create(ProviderSpec spec) {
            created.add(spec);
            return request -> {
                called.add(spec.id());
                requests.add(request);
                if (failure != null) {
                    throw failure;
                }
                return ProviderResponse.of(answer);
            };
        }
    }
}
