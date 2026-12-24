package io.github.promptfoo4j.langchain4j.agentic;

import dev.langchain4j.agentic.internal.InternalAgent;
import dev.langchain4j.agentic.observability.AgentAiServiceEvent;
import dev.langchain4j.agentic.observability.AgentListener;
import dev.langchain4j.agentic.observability.AgentRequest;
import dev.langchain4j.agentic.observability.PlannerModelResponse;
import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import dev.langchain4j.observability.api.event.AiServiceResponseReceivedEvent;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.Callable;

// One instance for all the agents, because a listener cannot be removed from an agent that the tests share.
final class UsageListener implements AgentListener {

    private static final UsageListener INSTANCE = new UsageListener();

    private final ThreadLocal<Usage> caller = new ThreadLocal<>();
    private final Map<AgenticScope, Usage> usages = Collections.synchronizedMap(new IdentityHashMap<>());

    private UsageListener() {}

    static <T> T observe(Object agent, Usage usage, Callable<T> call) throws Exception {
        if (unwrap(agent) instanceof InternalAgent internal) {
            synchronized (INSTANCE) {
                internal.registerInheritedParentListener(INSTANCE);
            }
        }
        INSTANCE.caller.set(usage);
        try {
            return call.call();
        } finally {
            INSTANCE.caller.remove();
            INSTANCE.usages.values().removeIf(value -> value == usage);
        }
    }

    // Quarkus injects a proxy that only has the methods of the declared type.
    private static Object unwrap(Object agent) {
        try {
            return agent.getClass().getMethod("arc_contextualInstance").invoke(agent);
        } catch (ReflectiveOperationException e) {
            return agent;
        }
    }

    @Override
    public boolean inheritedBySubagents() {
        return true;
    }

    // The first agent runs in the thread of the call, but its subagents may not.
    @Override
    public void beforeAgentInvocation(AgentRequest request) {
        Usage usage = caller.get();
        if (usage != null) {
            usages.put(request.agenticScope(), usage);
        }
    }

    @Override
    public void onAgentAiServiceEvent(AgentAiServiceEvent event) {
        if (event.aiServiceEvent() instanceof AiServiceResponseReceivedEvent received) {
            ChatResponse response = received.response();
            add(event.agenticScope(), response.modelName(), response.tokenUsage());
        }
    }

    @Override
    public void onPlannerModelResponse(PlannerModelResponse response) {
        add(response.agenticScope(), response.modelName(), response.tokenUsage());
    }

    private void add(AgenticScope scope, String model, TokenUsage tokens) {
        Usage usage = usages.get(scope);
        if (usage != null) {
            usage.add(model, tokens);
        }
    }
}
