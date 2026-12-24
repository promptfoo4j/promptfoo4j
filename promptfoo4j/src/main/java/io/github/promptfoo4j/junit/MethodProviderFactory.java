package io.github.promptfoo4j.junit;

import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.Provider;
import io.github.promptfoo4j.core.ProviderFactory;
import io.github.promptfoo4j.core.ProviderRequest;
import io.github.promptfoo4j.core.ProviderResponse;
import io.github.promptfoo4j.core.ProviderSpec;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.platform.commons.support.AnnotationSupport;
import org.junit.platform.commons.support.HierarchyTraversalMode;

final class MethodProviderFactory implements ProviderFactory {

    private static final String PREFIX = "java:";

    private final Class<?> testClass;
    private final TestInstanceHolder instances;

    MethodProviderFactory(Class<?> testClass, TestInstanceHolder instances) {
        this.testClass = testClass;
        this.instances = instances;
    }

    @Override
    public boolean supports(ProviderSpec spec) {
        return spec.id().startsWith(PREFIX);
    }

    @Override
    public Provider create(ProviderSpec spec) {
        if (!spec.config().isEmpty()) {
            throw new ConfigException("Provider \"" + spec.id() + "\" does not accept \"config\"");
        }
        Method method = findMethod(spec.id().substring(PREFIX.length()));
        checkSignature(method);
        method.setAccessible(true);
        return request -> invoke(method, request);
    }

    private Method findMethod(String name) {
        for (Class<?> type = testClass; type != null; type = type.getEnclosingClass()) {
            List<Method> methods = new ArrayList<>(AnnotationSupport.findAnnotatedMethods(
                    type, PromptfooProvider.class, HierarchyTraversalMode.TOP_DOWN));
            methods.removeIf(method ->
                    !method.getAnnotation(PromptfooProvider.class).value().equals(name));
            if (methods.size() > 1) {
                throw new ConfigException("More than one @PromptfooProvider(\"" + name + "\") in " + type.getName());
            }
            if (!methods.isEmpty()) {
                return methods.get(0);
            }
        }
        throw new ConfigException("No @PromptfooProvider(\"" + name + "\") method in " + testClass.getName());
    }

    private static void checkSignature(Method method) {
        boolean validReturn =
                method.getReturnType() == String.class || method.getReturnType() == ProviderResponse.class;
        boolean validParameters = List.of(method.getParameterTypes()).stream()
                .allMatch(type -> type == String.class || type == Map.class);
        if (!validReturn || !validParameters) {
            throw new ConfigException("@PromptfooProvider method " + method
                    + " must take only String and Map parameters and return String or ProviderResponse");
        }
    }

    private ProviderResponse invoke(Method method, ProviderRequest request) throws Exception {
        Object[] arguments = List.of(method.getParameterTypes()).stream()
                .map(type -> type == String.class ? request.prompt() : request.vars())
                .toArray();
        Object target = Modifier.isStatic(method.getModifiers()) ? null : instances.find(method.getDeclaringClass());
        try {
            Object output = method.invoke(target, arguments);
            return output instanceof String text ? ProviderResponse.of(text) : (ProviderResponse) output;
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Exception cause) {
                throw cause;
            }
            throw (Error) e.getCause();
        }
    }
}
