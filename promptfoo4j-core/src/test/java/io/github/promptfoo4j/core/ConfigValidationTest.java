package io.github.promptfoo4j.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConfigValidationTest {

    private static final String BASE = "prompts: [hi]\nproviders: [echo]\n";

    @TempDir
    Path dir;

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            scenarios: []                                               | scenarios
            tests: [{asert: []}]                                        | tests[0].asert
            tests: [{assert: [{type: javascript, value: 'true'}]}]      | tests[0].assert[0].type: "javascript"
            tests: [{assert: [{type: contians, value: a}]}]             | tests[0].assert[0].type: "contians"
            tests: [{assert: [{type: equals, value: a, transform: x}]}] | tests[0].assert[0].transform
            tests: [{options: {transform: x}}]                          | tests[0].options.transform
            tests: [{vars: {a: 'file://a.py'}}]                         | tests[0].vars.a
            defaultTest: {assert: [{type: python, value: 'True'}]}      | defaultTest.assert[0].type: "python"
            """)
    void rejectsUnsupportedFeaturesWithTheirPath(String yaml, String expected) {
        Suites.write(dir, "a.py", "");

        assertThatThrownBy(() -> Suites.load(dir, BASE + yaml))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining(expected)
                .hasMessageContaining("not supported by the Java engine");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            tests: [{assert: [{type: latency}]}]         | requires a "threshold"
            tests: [{assert: [{type: cost}]}]            | requires a "threshold"
            tests: [{assert: [{type: contains}]}]        | requires a "value"
            tests: [{vars: {a: 'file://missing.txt'}}]   | file not found
            tests: [{vars: {a: 'file://missing/*.txt'}}] | no files match
            tests: tests.yaml                            | use file://tests.yaml
            """)
    void rejectsInvalidConfiguration(String yaml, String expected) {
        assertThatThrownBy(() -> Suites.load(dir, BASE + yaml))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining(expected);
    }

    @Test
    void reportsTypeErrorsFoundByTheOfficialSchema() {
        assertThatThrownBy(() -> Suites.load(dir, BASE + "tests: [{threshold: high}]"))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("does not match the promptfoo schema")
                .hasMessageContaining("tests[0].threshold");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            tests: [{prompts: [hi, typo]}]                      | tests[0].prompts[1]: "typo" matches no prompt; available: hi
            tests: [{providers: ['open*']}]                     | tests[0].providers[0]: "open*" matches no provider; available: echo
            defaultTest: {prompts: [typo]}                      | defaultTest.prompts[0]: "typo"
            defaultTest: {providers: [typo]}                    | defaultTest.providers[0]: "typo"
            """)
    void rejectsFiltersThatMatchNothing(String yaml, String message) {
        assertThatThrownBy(() -> Suites.load(dir, BASE + yaml))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining(message);
    }

    @Test
    void rejectsADefaultFilterThatEveryTestReplaces() {
        assertThatThrownBy(() -> Suites.load(dir, BASE + """
                defaultTest: {prompts: [typo]}
                tests: [{prompts: [hi]}]
                """))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("defaultTest.prompts[0]");
    }

    @Test
    void acceptsAnEmptyFilter() {
        assertThat(Suites.load(dir, BASE + "tests: [{prompts: []}, {}]").cases()).hasSize(1);
    }

    @Test
    void acceptsKeysWithoutEffect() {
        assertThat(Suites.load(dir, BASE + "sharing: false\noutputPath: out.json").cases()).hasSize(1);
    }

    @Test
    void supportsYamlAnchors() {
        EvalSuite suite = Suites.load(dir, """
                prompts: [hi]
                providers: [echo]
                tests:
                  - vars: &shared {a: one}
                  - vars: *shared
                """);

        assertThat(suite.cases()).extracting(EvalCase::vars).allSatisfy(vars -> assertThat(vars)
                .containsEntry("a", "one"));
    }

    @Test
    void everySupportedKeyExistsInTheOfficialSchema() {
        Set<String> official = new HashSet<>();
        collectPropertyNames(ConfigSchema.source(), official);

        assertThat(official)
                .containsAll(SupportedKeys.ROOT)
                .containsAll(SupportedKeys.ROOT_WITHOUT_EFFECT)
                .containsAll(SupportedKeys.PROMPT)
                .containsAll(SupportedKeys.PROVIDER)
                .containsAll(SupportedKeys.DEFAULT_TEST)
                .containsAll(SupportedKeys.TEST)
                .containsAll(SupportedKeys.TEST_OPTIONS)
                .containsAll(SupportedKeys.ASSERTION)
                .containsAll(SupportedKeys.ASSERTION_SET);
    }

    private static void collectPropertyNames(JsonNode node, Set<String> names) {
        if (node.path("properties").isObject()) {
            node.get("properties").fieldNames().forEachRemaining(names::add);
        }
        node.forEach(child -> collectPropertyNames(child, names));
    }
}
