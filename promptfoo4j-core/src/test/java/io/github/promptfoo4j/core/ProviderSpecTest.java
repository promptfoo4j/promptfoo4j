package io.github.promptfoo4j.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProviderSpecTest {

    @TempDir
    Path dir;

    @Test
    void knowsItsPositionAndTheEnvironmentOfTheFile() {
        ProviderSpec spec = load("env: {REGION: br}", "{id: a:b}");

        assertThat(spec.path()).isEqualTo("providers[0]");
        assertThat(spec.env("REGION")).contains("br");
        assertThat(spec.env("PATH")).contains(System.getenv("PATH"));
        assertThat(spec.env("PROMPTFOO4J_MISSING")).isEmpty();
    }

    @Test
    void rendersEnvironmentVariablesButNoOtherTemplate() {
        ProviderSpec spec = load("env: {MODEL: m1, KEY: 's$cret'}", """
                {id: 'a:{{ env.MODEL }}', label: "{{env['MODEL'] | upper}}", config: {
                  key: '{{env.KEY}}', deep: [{x: 'v-{{ env.KEY }}'}], n: 1,
                  missing: '{{ env.PROMPTFOO4J_MISSING }}', fallback: "{{ env.PROMPTFOO4J_MISSING | default('d') }}",
                  other: '{{ ticket }}'}}""");

        assertThat(spec.id()).isEqualTo("a:m1");
        assertThat(spec.label()).contains("M1");
        assertThat(spec.config()).isEqualTo(Map.of(
                "key", "s$cret",
                "deep", List.of(Map.of("x", "v-s$cret")),
                "n", 1,
                "missing", "{{ env.PROMPTFOO4J_MISSING }}",
                "fallback", "d",
                "other", "{{ ticket }}"));
        assertThat(spec.toString()).doesNotContain("s$cret");
    }

    @Test
    void reportsAnInvalidTemplateWithItsPosition() {
        assertThatThrownBy(() -> load("env: {A: a}", "{id: 'a:{{ env.A | shout }}'}"))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("providers[0]")
                .hasMessageContaining("\"shout\"");
    }

    private ProviderSpec load(String env, String provider) {
        return Suites.load(dir, "prompts: [hi]\n" + env + "\nproviders: [" + provider + "]")
                .cases().get(0).provider();
    }
}
