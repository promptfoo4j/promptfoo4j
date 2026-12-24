package io.github.promptfoo4j.core;

import java.util.Map;
import java.util.Objects;

/** Input to a provider. Immutable. */
public final class ProviderRequest {

    private final String prompt;
    private final Map<String, Object> vars;

    private ProviderRequest(String prompt, Map<String, Object> vars) {
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.vars = Immutable.copyOf(Objects.requireNonNull(vars, "vars"));
    }

    public static ProviderRequest of(String prompt, Map<String, Object> vars) {
        return new ProviderRequest(prompt, vars);
    }

    /** Rendered prompt. */
    public String prompt() {
        return prompt;
    }

    /** Variables of the test case after rendering, as an unmodifiable map. */
    public Map<String, Object> vars() {
        return vars;
    }
}
