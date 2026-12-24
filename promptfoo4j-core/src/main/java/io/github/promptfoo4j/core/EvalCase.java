package io.github.promptfoo4j.core;

import java.util.List;
import java.util.Map;

/** One combination of prompt, provider, variables and repetition. */
public final class EvalCase {

    private final String displayName;
    private final Prompt prompt;
    private final ProviderSpec provider;
    private final Map<String, Object> vars;
    private final List<AssertionSpec> assertions;
    private final Double threshold;
    private final String providerOutput;
    private final EvalContext context;

    EvalCase(
            String displayName,
            Prompt prompt,
            ProviderSpec provider,
            Map<String, Object> vars,
            List<AssertionSpec> assertions,
            Double threshold,
            String providerOutput,
            EvalContext context) {
        this.displayName = displayName;
        this.prompt = prompt;
        this.provider = provider;
        this.vars = vars;
        this.assertions = assertions;
        this.threshold = threshold;
        this.providerOutput = providerOutput;
        this.context = context;
    }

    public String displayName() {
        return displayName;
    }

    public Prompt prompt() {
        return prompt;
    }

    public ProviderSpec provider() {
        return provider;
    }

    /** Variables as declared, before files are loaded and templates are rendered. */
    public Map<String, Object> vars() {
        return vars;
    }

    List<AssertionSpec> assertions() {
        return assertions;
    }

    Double threshold() {
        return threshold;
    }

    String providerOutput() {
        return providerOutput;
    }

    EvalContext context() {
        return context;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
