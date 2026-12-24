package io.github.promptfoo4j.langchain4j.agentic;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agentic.scope.AgenticSystemSuspendedException;
import dev.langchain4j.agentic.scope.ResultWithAgenticScope;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import io.github.promptfoo4j.core.Provider;
import io.github.promptfoo4j.core.ProviderRequest;
import io.github.promptfoo4j.core.ProviderResponse;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

final class AgentProvider implements Provider {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Class<?> type;
    private final Supplier<?> target;
    private final AgentCall call;
    private final Pricing pricing;

    AgentProvider(Class<?> type, Supplier<?> target, AgentCall call, Pricing pricing) {
        this.type = type;
        this.target = target;
        this.call = call;
        this.pricing = pricing;
    }

    @Override
    public ProviderResponse call(ProviderRequest request) throws Exception {
        Object agent = target.get();
        Map<String, Object> vars = variables(request);
        Usage usage = new Usage();
        Object result;
        try {
            result = UsageListener.observe(agent, usage, () -> call.invoke(agent, vars));
        } catch (AgenticSystemSuspendedException e) {
            throw waiting(e.scope().pendingResponseIds());
        }
        ProviderResponse.Builder response = ProviderResponse.builder(text(result));
        usage.report(response, pricing);
        return response.build();
    }

    private Map<String, Object> variables(ProviderRequest request) {
        Map<String, Object> vars = new HashMap<>(request.vars());
        vars.values().removeIf(value -> value == null);
        vars.putIfAbsent("prompt", request.prompt());
        if (SupervisorAgent.class.isAssignableFrom(type)) {
            vars.putIfAbsent("request", request.prompt());
        }
        return vars;
    }

    private String text(Object result) throws JsonProcessingException {
        Object value = result;
        if (result instanceof ResultWithAgenticScope<?> scoped) {
            if (scoped.suspended()) {
                throw waiting(scoped.agenticScope().pendingResponseIds());
            }
            value = scoped.result();
        }
        if (value == null) {
            throw new IllegalStateException(
                    (call instanceof AgentMethod ? call : type.getSimpleName())
                            + " returned nothing; check its outputKey");
        }
        return value instanceof String text ? text : MAPPER.writeValueAsString(value);
    }

    private static IllegalStateException waiting(Set<String> ids) {
        return new IllegalStateException("the agent stopped, waiting for a response from outside: " + ids);
    }
}
