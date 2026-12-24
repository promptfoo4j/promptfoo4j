package io.github.promptfoo4j.langchain4j.agentic;

import dev.langchain4j.agentic.UntypedAgent;
import io.github.promptfoo4j.core.Provider;
import io.github.promptfoo4j.core.ProviderAdapter;
import io.github.promptfoo4j.core.ProviderSpec;
import java.util.function.Supplier;

/**
 * Uses an agent of the application, built with LangChain4j Agentic, as a provider.
 *
 * <p>Supports {@link UntypedAgent} and any type with one agent method, which receives the variables of the test case
 * by name. The only options are {@code inputCost} and {@code outputCost}.
 */
public final class AgentAdapter implements ProviderAdapter {

    /** Creates the adapter. Usually called by {@link java.util.ServiceLoader}. */
    public AgentAdapter() {}

    @Override
    public boolean supports(Class<?> type) {
        return UntypedAgent.class.isAssignableFrom(type) || !AgentMethod.find(type).isEmpty();
    }

    @Override
    public Provider create(Class<?> type, Supplier<?> target, ProviderSpec spec) {
        Pricing pricing = Pricing.read(spec);
        AgentCall call = UntypedAgent.class.isAssignableFrom(type)
                ? (agent, vars) -> ((UntypedAgent) agent).invoke(vars)
                : AgentMethod.of(type, spec);
        return new AgentProvider(type, target, call, pricing);
    }
}
