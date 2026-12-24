package io.github.promptfoo4j.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ApiContractTest {

    private static final String YAML = """
            prompts: ['{{a}}']
            providers: [{id: custom, config: {apiKey: SECRET, nested: {list: [1]}}}]
            tests: [{vars: {a: x, b: null}, assert: [{type: equals, value: '{{a}}'}]}]
            """;

    @TempDir
    Path dir;

    @Test
    void providersCannotChangeTheVariablesUsedByAssertions() {
        EvalResult result = Suites.run(dir, YAML, factory(request -> {
            request.vars().put("a", "changed");
            return ProviderResponse.of("changed");
        })).get(0);

        assertThat(result.passed()).isFalse();
        assertThat(result.error()).get().extracting(Throwable::getCause).isInstanceOf(
                UnsupportedOperationException.class);
    }

    @Test
    void casesAreImmutable() {
        EvalCase evalCase = Suites.load(dir, YAML).cases().get(0);
        Map<?, ?> nested = (Map<?, ?>) evalCase.provider().config().get("nested");

        assertThat(evalCase.vars()).containsEntry("b", null);
        assertThatThrownBy(() -> evalCase.vars().put("a", "y")).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> evalCase.provider().config().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> ((List<?>) nested.get("list")).clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void providerDescriptionHidesOptionValues() {
        ProviderSpec provider = Suites.load(dir, YAML).cases().get(0).provider();

        assertThat(provider).hasToString("ProviderSpec[id=custom, label=null, config=[apiKey, nested]]");
    }

    @Test
    void rejectsCasesFromAnotherSuite() {
        EvalSuite suite = Suites.load(dir, YAML);
        EvalCase foreign = Suites.load(dir, YAML).cases().get(0);
        EvalRunner runner = EvalRunner.create(suite, List.of(factory(request -> ProviderResponse.of("x"))));

        assertThatThrownBy(() -> runner.run(foreign))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does not belong to the suite");
    }

    @Test
    void rejectsNullArguments() {
        assertThatThrownBy(() -> EvalSuite.load(null)).isInstanceOf(NullPointerException.class).hasMessage("file");
        assertThatThrownBy(() -> EvalRunner.create(null, List.of()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("suite");
        assertThatThrownBy(() -> ProviderResponse.of(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("output");
    }

    @Test
    void buildsResponsesWithUsage() {
        ProviderResponse response = ProviderResponse.builder("ok")
                .inputTokens(10)
                .outputTokens(2)
                .cost(0.5)
                .build();

        assertThat(response.inputTokens()).hasValue(10);
        assertThat(response.outputTokens()).hasValue(2);
        assertThat(response.cost()).hasValue(0.5);
        assertThat(ProviderResponse.of("ok").cost()).isEmpty();
        assertThatThrownBy(() -> ProviderResponse.builder("ok").cost(Double.NaN))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ProviderResponse.builder("ok").inputTokens(-1))
                .isInstanceOf(IllegalArgumentException.class);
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
