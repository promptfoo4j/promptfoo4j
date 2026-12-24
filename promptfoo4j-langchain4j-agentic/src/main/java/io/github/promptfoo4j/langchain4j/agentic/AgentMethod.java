package io.github.promptfoo4j.langchain4j.agentic;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.declarative.A2AClientAgent;
import dev.langchain4j.agentic.declarative.ConditionalAgent;
import dev.langchain4j.agentic.declarative.LoopAgent;
import dev.langchain4j.agentic.declarative.LoopCounter;
import dev.langchain4j.agentic.declarative.McpClientAgent;
import dev.langchain4j.agentic.declarative.ParallelAgent;
import dev.langchain4j.agentic.declarative.ParallelMapperAgent;
import dev.langchain4j.agentic.declarative.PlannerAgent;
import dev.langchain4j.agentic.declarative.SequenceAgent;
import dev.langchain4j.agentic.declarative.SupervisorAgent;
import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.agentic.scope.AgenticScopeAccess;
import dev.langchain4j.invocation.InvocationParameters;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.ParameterNameResolver;
import dev.langchain4j.service.TokenStream;
import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.ProviderSpec;
import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class AgentMethod implements AgentCall {

    private static final List<Class<? extends Annotation>> ANNOTATIONS = List.of(
            Agent.class,
            SequenceAgent.class,
            LoopAgent.class,
            ConditionalAgent.class,
            ParallelAgent.class,
            ParallelMapperAgent.class,
            SupervisorAgent.class,
            PlannerAgent.class,
            A2AClientAgent.class,
            McpClientAgent.class);

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private final Method method;

    private AgentMethod(Method method) {
        this.method = method;
    }

    static List<Method> find(Class<?> type) {
        return Arrays.stream(type.getMethods())
                .filter(method -> !method.isBridge())
                .filter(method -> ANNOTATIONS.stream().anyMatch(method::isAnnotationPresent))
                .toList();
    }

    static AgentMethod of(Class<?> type, ProviderSpec spec) {
        List<Method> methods = find(type);
        if (methods.size() > 1) {
            throw ConfigException.at(spec.path(), "more than one agent method in " + type.getSimpleName());
        }
        Method method = methods.get(0);
        if (TokenStream.class.isAssignableFrom(method.getReturnType())) {
            throw ConfigException.unsupported(spec.path(), describe(method) + " with the return type TokenStream");
        }
        for (Parameter parameter : method.getParameters()) {
            check(parameter, method, spec);
        }
        method.setAccessible(true);
        return new AgentMethod(method);
    }

    private static void check(Parameter parameter, Method method, ProviderSpec spec) {
        Class<?> type = parameter.getType();
        if (parameter.isAnnotationPresent(MemoryId.class)) {
            if (!type.isAssignableFrom(String.class)) {
                throw ConfigException.at(
                        spec.path(),
                        "the @MemoryId parameter of " + describe(method) + " must be a String or an Object");
            }
        } else if (type == AgenticScope.class
                || type == InvocationParameters.class
                || parameter.isAnnotationPresent(LoopCounter.class)) {
            throw ConfigException.unsupported(
                    spec.path(), describe(method) + " with a parameter of the type " + type.getSimpleName());
        } else if (!ParameterNameResolver.hasName(parameter) && !parameter.isNamePresent()) {
            throw ConfigException.at(
                    spec.path(),
                    "a parameter of " + describe(method) + " has no name; add @V, or compile with -parameters");
        }
    }

    @Override
    public Object invoke(Object agent, Map<String, Object> vars) throws Exception {
        Parameter[] parameters = method.getParameters();
        Object[] arguments = new Object[parameters.length];
        String memoryId = null;
        for (int i = 0; i < parameters.length; i++) {
            if (parameters[i].isAnnotationPresent(MemoryId.class)) {
                // Test cases must not see the conversations of each other.
                memoryId = UUID.randomUUID().toString();
                arguments[i] = memoryId;
            } else {
                arguments[i] = argument(parameters[i], vars);
            }
        }
        try {
            return method.invoke(agent, arguments);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Exception cause) {
                throw cause;
            }
            throw (Error) e.getCause();
        } finally {
            // Only the types that declare this interface can delete it: a single agent also implements it, and fails.
            if (memoryId != null && AgenticScopeAccess.class.isAssignableFrom(method.getDeclaringClass())) {
                ((AgenticScopeAccess) agent).deleteAgenticScope(memoryId);
            }
        }
    }

    private Object argument(Parameter parameter, Map<String, Object> vars) {
        String name = ParameterNameResolver.name(parameter);
        Object value = vars.get(name);
        if (value == null) {
            throw new IllegalArgumentException(describe(method) + ": the variable \"" + name + "\" is not set");
        }
        Class<?> type = parameter.getType();
        if (type == Object.class || type == String.class && value instanceof String) {
            return value;
        }
        try {
            if (type != String.class) {
                return MAPPER.convertValue(value, MAPPER.constructType(parameter.getParameterizedType()));
            }
        } catch (IllegalArgumentException e) {
            throw unreadable(name, parameter, e);
        }
        throw unreadable(name, parameter, null);
    }

    private IllegalArgumentException unreadable(String name, Parameter parameter, Exception cause) {
        return new IllegalArgumentException(
                describe(method) + ": the variable \"" + name + "\" cannot be read as "
                        + parameter.getParameterizedType().getTypeName(),
                cause);
    }

    private static String describe(Method method) {
        return method.getDeclaringClass().getSimpleName() + "." + method.getName();
    }

    @Override
    public String toString() {
        return describe(method);
    }
}
