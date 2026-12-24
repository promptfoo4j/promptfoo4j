package io.github.promptfoo4j.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AssertionsTest {

    @TempDir
    Path dir;

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {type: equals, value: Hello big World}               | true
            {type: equals, value: hello}                         | false
            {type: not-equals, value: hello}                     | true
            {type: equals, value: {a: 1}}                        | false
            {type: contains, value: big}                         | true
            {type: contains, value: BIG}                         | false
            {type: icontains, value: BIG}                        | true
            {type: not-contains, value: big}                     | false
            {type: contains, value: '{{word}}'}                  | true
            {type: contains-any, value: [small, big]}            | true
            {type: contains-any, value: 'small, big'}            | true
            {type: contains-all, value: [small, big]}            | false
            {type: icontains-all, value: [HELLO, world]}         | true
            {type: icontains-any, value: [WORLD]}                | true
            {type: starts-with, value: Hello}                    | true
            {type: starts-with, value: big}                      | false
            {type: regex, value: 'W\\w+$'}                       | true
            {type: regex, value: '('}                            | false
            {type: not-regex, value: '('}                        | false
            {type: levenshtein, value: Hello bag World}          | true
            {type: levenshtein, value: Bye}                      | false
            {type: levenshtein, value: Hallo bag, threshold: 20} | true
            {type: word-count, value: 3}                         | true
            {type: word-count, value: {min: 4}}                  | false
            {type: word-count, value: {min: 1, max: 3}}          | true
            {type: latency, threshold: 60000}                    | true
            {type: not-latency, threshold: 60000}                | false
            """)
    void evaluates(String assertion, boolean expected) {
        EvalResult result = single("""
                prompts: [Hello big World]
                providers: [echo]
                tests: [{vars: {word: big}, assert: [%s]}]
                """.formatted(assertion));

        assertThat(result.passed()).isEqualTo(expected);
        assertThat(result.score()).isEqualTo(expected ? 1 : 0);
    }

    @Test
    void comparesJsonStructurally() {
        assertThat(single("""
                prompts: [p]
                providers: [echo]
                tests:
                  - providerOutput: '{"b": [1.0, true], "a": 1}'
                    assert: [{type: equals, value: {a: 1, b: [1, true]}}]
                """).passed()).isTrue();
    }

    @Test
    void readsNumbersAsJavaScriptDoes() {
        assertThat(single("""
                prompts: ['{{n}}']
                providers: [echo]
                tests: [{vars: {n: 5.0}, assert: [{type: equals, value: 5.0}, {type: equals, value: '5'}]}]
                """).passed()).isTrue();
    }

    @Test
    void failsWhenAnyAssertionFailsWithoutThreshold() {
        EvalResult result = weighted("");

        assertThat(result.passed()).isFalse();
        assertThat(result.score()).isEqualTo(0.75);
    }

    @Test
    void thresholdOverridesIndividualFailures() {
        assertThat(weighted("threshold: 0.7,").passed()).isTrue();
        assertThat(weighted("threshold: 0.8,").passed()).isFalse();
    }

    private EvalResult weighted(String threshold) {
        return single("""
                prompts: [abc]
                providers: [echo]
                tests: [{%s assert: [{type: contains, value: a, weight: 3}, {type: contains, value: z}]}]
                """.formatted(threshold));
    }

    @Test
    void assertionWithoutWeightNeverFailsTheTest() {
        EvalResult result = single("""
                prompts: [abc]
                providers: [echo]
                tests: [{assert: [{type: contains, value: a}, {type: contains, value: z, weight: 0}]}]
                """);

        assertThat(result.passed()).isTrue();
        assertThat(result.score()).isEqualTo(1);
        assertThat(result.assertions().get(1).passed()).isTrue();
        assertThat(result.assertions().get(1).score()).isZero();
    }

    @Test
    void assertSetWithoutWeightCanStillFailTheTest() {
        EvalResult result = single("""
                prompts: [abc]
                providers: [echo]
                tests:
                  - assert:
                      - {type: contains, value: a}
                      - {type: assert-set, weight: 0, assert: [{type: contains, value: z}]}
                """);

        assertThat(result.passed()).isFalse();
        assertThat(result.score()).isEqualTo(1);
    }

    @Test
    void assertSetCountsAsOneAssertion() {
        EvalResult result = single("""
                prompts: [abc]
                providers: [echo]
                tests:
                  - assert:
                      - type: assert-set
                        threshold: 0.5
                        assert: [{type: contains, value: a}, {type: contains, value: z}]
                      - {type: contains, value: b}
                """);

        assertThat(result.passed()).isTrue();
        assertThat(result.score()).isEqualTo(0.75);
        assertThat(result.assertions().get(0).children()).hasSize(2);
    }

    @Test
    void checksReportedCost() {
        ProviderFactory paid = factory(request -> ProviderResponse.builder("ok").cost(0.02).build());
        String yaml = """
                prompts: [p]
                providers: [custom]
                tests: [{assert: [{type: cost, threshold: %s}]}]
                """;

        assertThat(Suites.run(dir, yaml.formatted("0.03"), paid).get(0).passed()).isTrue();
        assertThat(Suites.run(dir, yaml.formatted("0.01"), paid).get(0).passed()).isFalse();
    }

    @Test
    void unknownCostIsAnError() {
        EvalResult result = single("""
                prompts: [p]
                providers: [echo]
                tests: [{assert: [{type: cost, threshold: 1}]}]
                """);

        assertThat(result.hasError()).isTrue();
        assertThatThrownBy(result::output).isInstanceOf(EvalExecutionException.class).hasMessageContaining("cost");
    }

    @Test
    void providerFailureIsAnErrorAndNotAFailedAssertion() {
        EvalResult result = Suites.run(dir, "prompts: [p]\nproviders: [custom]", factory(request -> {
            throw new IllegalStateException("boom");
        })).get(0);

        assertThat(result.passed()).isFalse();
        assertThatThrownBy(result::assertPassed)
                .isInstanceOf(EvalExecutionException.class)
                .hasMessageContaining("boom")
                .hasCauseInstanceOf(IllegalStateException.class);
    }

    @Test
    void doesNotExecuteTemplatesFoundInOutputs() {
        EvalResult result = single("""
                prompts: [p]
                providers: [echo]
                tests: [{providerOutput: '{{ env.HOME }}', assert: [{type: contains, value: env.HOME}]}]
                """);

        assertThat(result.passed()).isTrue();
    }

    @Test
    void describesFailures() {
        EvalResult result = weighted("threshold: 0.8,");

        assertThatThrownBy(result::assertPassed).isInstanceOf(AssertionError.class).hasMessage("""
                Aggregate score 0.75 < 0.8 threshold
                  ✓ contains "a"  1.00
                  ✗ contains "z"  0.00  Expected output to contain "z"
                Output: abc""");
    }

    @Test
    void unknownProviderIsAConfigurationError() {
        assertThatThrownBy(() -> Suites.run(dir, "prompts: [p]\nproviders: ['openai:gpt']"))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("openai:gpt");
    }

    private EvalResult single(String yaml) {
        return Suites.run(dir, yaml).get(0);
    }

    private static ProviderFactory factory(Provider provider) {
        return new ProviderFactory() {
            @Override
            public boolean supports(ProviderSpec spec) {
                return spec.id().equals("custom");
            }

            @Override
            public Provider create(ProviderSpec spec) {
                return provider;
            }
        };
    }
}
