package io.github.promptfoo4j.core;

import java.util.Map;

/** One combination of prompt, provider, variables and repetition. Immutable. */
public final class EvalCase {

    private final String displayName;
    private final Prompt prompt;
    private final ProviderSpec provider;
    private final Map<String, Object> vars;
    private final TestSpec test;
    private final EvalContext context;

    EvalCase(
            String displayName,
            Prompt prompt,
            ProviderSpec provider,
            Map<String, Object> vars,
            TestSpec test,
            EvalContext context) {
        this.displayName = displayName;
        this.prompt = prompt;
        this.provider = provider;
        this.vars = Immutable.copyOf(vars);
        this.test = test;
        this.context = context;
    }

    /** Name that identifies the combination in results. */
    public String displayName() {
        return displayName;
    }

    public Prompt prompt() {
        return prompt;
    }

    public ProviderSpec provider() {
        return provider;
    }

    /** Variables before files are loaded and templates are rendered, as an unmodifiable map. */
    public Map<String, Object> vars() {
        return vars;
    }

    TestSpec test() {
        return test;
    }

    EvalContext context() {
        return context;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
