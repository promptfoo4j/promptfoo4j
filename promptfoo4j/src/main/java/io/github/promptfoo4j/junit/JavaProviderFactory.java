package io.github.promptfoo4j.junit;

import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.Provider;
import io.github.promptfoo4j.core.ProviderAdapter;
import io.github.promptfoo4j.core.ProviderFactory;
import io.github.promptfoo4j.core.ProviderRequest;
import io.github.promptfoo4j.core.ProviderResponse;
import io.github.promptfoo4j.core.ProviderSpec;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.function.Supplier;
import org.junit.platform.commons.support.AnnotationSupport;
import org.junit.platform.commons.support.HierarchyTraversalMode;

final class JavaProviderFactory implements ProviderFactory {

    private static final String PREFIX = "java:";

    private final Class<?> testClass;
    private final TestInstanceHolder instances;

    JavaProviderFactory(Class<?> testClass, TestInstanceHolder instances) {
        this.testClass = testClass;
        this.instances = instances;
    }

    @Override
    public boolean supports(ProviderSpec spec) {
        return spec.id().startsWith(PREFIX);
    }

    @Override
    public Provider create(ProviderSpec spec) {
        Member member = findMember(spec.id().substring(PREFIX.length()));
        return member instanceof Method method ? fromMethod(method, spec) : fromField((Field) member, spec);
    }

    private Member findMember(String name) {
        for (Class<?> type = testClass; type != null; type = type.getEnclosingClass()) {
            List<Member> members = new ArrayList<>();
            members.addAll(AnnotationSupport.findAnnotatedMethods(
                    type, PromptfooProvider.class, HierarchyTraversalMode.TOP_DOWN).stream()
                    .filter(method -> hasName(method.getAnnotation(PromptfooProvider.class), name))
                    .toList());
            members.addAll(AnnotationSupport.findAnnotatedFields(
                    type,
                    PromptfooProvider.class,
                    field -> hasName(field.getAnnotation(PromptfooProvider.class), name),
                    HierarchyTraversalMode.TOP_DOWN));
            if (members.size() > 1) {
                throw new ConfigException("More than one @PromptfooProvider(\"" + name + "\") in " + type.getName());
            }
            if (!members.isEmpty()) {
                return members.get(0);
            }
        }
        throw new ConfigException(
                "No @PromptfooProvider(\"" + name + "\") method or field in " + testClass.getName());
    }

    private static boolean hasName(PromptfooProvider annotation, String name) {
        return annotation != null && annotation.value().equals(name);
    }

    private Provider fromMethod(Method method, ProviderSpec spec) {
        rejectConfig(spec);
        checkSignature(method);
        method.setAccessible(true);
        return request -> invoke(method, request);
    }

    private Provider fromField(Field field, ProviderSpec spec) {
        field.setAccessible(true);
        Supplier<Object> target = () -> read(field);
        Class<?> type = field.getType();
        if (Provider.class.isAssignableFrom(type)) {
            rejectConfig(spec);
            return request -> ((Provider) target.get()).call(request);
        }
        for (ProviderAdapter adapter : ServiceLoader.load(ProviderAdapter.class)) {
            if (adapter.supports(type)) {
                return adapter.create(type, target, spec);
            }
        }
        throw ConfigException.at(
                spec.path(),
                "no adapter found for the type " + type.getName() + " of the field " + describe(field)
                        + "; add the module that supports it, such as promptfoo4j-langchain4j for a ChatModel "
                        + "of LangChain4j");
    }

    private static void rejectConfig(ProviderSpec spec) {
        if (!spec.config().isEmpty()) {
            throw new ConfigException("Provider \"" + spec.id() + "\" does not accept \"config\"");
        }
    }

    private static void checkSignature(Method method) {
        boolean validReturn =
                method.getReturnType() == String.class || method.getReturnType() == ProviderResponse.class;
        boolean validParameters = List.of(method.getParameterTypes()).stream()
                .allMatch(type -> type == String.class || type == Map.class || type.isRecord());
        if (!validReturn || !validParameters) {
            throw new ConfigException("@PromptfooProvider method " + method
                    + " must take only String, Map and record parameters and return String or ProviderResponse");
        }
        List.of(method.getParameterTypes()).stream().filter(Class::isRecord).forEach(RecordBinder::check);
    }

    private ProviderResponse invoke(Method method, ProviderRequest request) throws Exception {
        Object[] arguments = List.of(method.getParameterTypes()).stream()
                .map(type -> argument(type, request))
                .toArray();
        try {
            Object output = method.invoke(instanceOf(method), arguments);
            return output instanceof String text ? ProviderResponse.of(text) : (ProviderResponse) output;
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Exception cause) {
                throw cause;
            }
            throw (Error) e.getCause();
        }
    }

    private static Object argument(Class<?> type, ProviderRequest request) {
        if (type == String.class) {
            return request.prompt();
        }
        return type == Map.class ? request.vars() : RecordBinder.bind(type, request.vars());
    }

    private Object read(Field field) {
        Object value;
        try {
            value = field.get(instanceOf(field));
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        if (value == null) {
            throw new IllegalStateException("the field " + describe(field)
                    + " is null; set it before the provider is called, for example in a @BeforeEach method");
        }
        return value;
    }

    private Object instanceOf(Member member) {
        return Modifier.isStatic(member.getModifiers()) ? null : instances.find(member.getDeclaringClass());
    }

    private static String describe(Field field) {
        return field.getDeclaringClass().getSimpleName() + "." + field.getName();
    }
}
