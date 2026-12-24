package io.github.promptfoo4j.langchain4j.agentic;

import dev.langchain4j.agentic.scope.AgenticScope;
import java.lang.reflect.Proxy;
import java.util.Set;

final class AgenticScopes {

    private AgenticScopes() {}

    static AgenticScope waitingFor(String id) {
        return (AgenticScope) Proxy.newProxyInstance(
                AgenticScope.class.getClassLoader(),
                new Class<?>[] {AgenticScope.class},
                (proxy, method, args) -> method.getName().equals("pendingResponseIds") ? Set.of(id) : null);
    }
}
