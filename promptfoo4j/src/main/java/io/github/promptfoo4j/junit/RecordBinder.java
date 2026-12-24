package io.github.promptfoo4j.junit;

import io.github.promptfoo4j.core.ConfigException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class RecordBinder {

    private static final Set<Class<?>> INTEGERS = Set.of(int.class, Integer.class, long.class, Long.class);
    private static final Set<Class<?>> DECIMALS = Set.of(double.class, Double.class, BigDecimal.class);
    private static final Set<Class<?>> OTHERS = Set.of(String.class, boolean.class, Boolean.class, Object.class);

    private RecordBinder() {}

    static void check(Class<?> type) {
        checkRecord(type, new HashSet<>());
    }

    static Object bind(Class<?> type, Map<String, Object> vars) {
        return bindRecord(type, vars, "", type.getSimpleName() + ".");
    }

    private static void checkRecord(Class<?> type, Set<Class<?>> checked) {
        if (!checked.add(type)) {
            return;
        }
        for (RecordComponent component : type.getRecordComponents()) {
            checkType(component.getGenericType(), type.getSimpleName() + "." + component.getName(), checked);
        }
    }

    private static void checkType(Type type, String component, Set<Class<?>> checked) {
        if (type instanceof Class<?> raw) {
            if (raw.isRecord()) {
                checkRecord(raw, checked);
                return;
            }
            if (INTEGERS.contains(raw) || DECIMALS.contains(raw) || OTHERS.contains(raw)) {
                return;
            }
        }
        if (type instanceof ParameterizedType generic) {
            Type[] arguments = generic.getActualTypeArguments();
            Type raw = generic.getRawType();
            boolean textKeys = raw == Map.class && arguments[0] == String.class;
            if (raw == List.class || raw == Optional.class || textKeys) {
                checkType(arguments[arguments.length - 1], component, checked);
                return;
            }
        }
        throw new ConfigException(component + ": the type " + type.getTypeName()
                + " is not supported; use String, boolean, int, long, double, BigDecimal, Object, a record, "
                + "or a List, Map<String, ...> or Optional of them");
    }

    private static Object bindRecord(Class<?> type, Map<?, ?> values, String path, String component) {
        RecordComponent[] components = type.getRecordComponents();
        Object[] arguments = new Object[components.length];
        for (int i = 0; i < components.length; i++) {
            String name = components[i].getName();
            String owner = path.isEmpty() ? component + name : component;
            String variable = path.isEmpty() ? name : path + "." + name;
            arguments[i] = convert(values.get(name), components[i].getGenericType(), variable, owner);
        }
        return create(type, components, arguments);
    }

    private static Object convert(Object value, Type type, String path, String component) {
        if (type instanceof ParameterizedType generic) {
            return convertGeneric(value, generic, path, component);
        }
        if (value == null) {
            throw new IllegalArgumentException(component + ": the variable \"" + path + "\" is not set");
        }
        Class<?> raw = (Class<?>) type;
        if (raw == Object.class) {
            return value;
        }
        if (raw == String.class) {
            return cast(value, String.class, "a string", path, component);
        }
        if (raw == boolean.class || raw == Boolean.class) {
            return cast(value, Boolean.class, "true or false", path, component);
        }
        if (raw.isRecord()) {
            return bindRecord(raw, cast(value, Map.class, "an object", path, component), path, component);
        }
        return number(value, raw, path, component);
    }

    private static Object convertGeneric(Object value, ParameterizedType type, String path, String component) {
        Type[] arguments = type.getActualTypeArguments();
        Type item = arguments[arguments.length - 1];
        if (type.getRawType() == Optional.class) {
            return value == null ? Optional.empty() : Optional.of(convert(value, item, path, component));
        }
        if (value == null) {
            throw new IllegalArgumentException(component + ": the variable \"" + path + "\" is not set");
        }
        if (type.getRawType() == List.class) {
            List<Object> items = new ArrayList<>();
            for (Object element : cast(value, List.class, "a list", path, component)) {
                items.add(convert(element, item, path + "[" + items.size() + "]", component));
            }
            return List.copyOf(items);
        }
        Map<Object, Object> entries = new LinkedHashMap<>();
        Map<?, ?> source = cast(value, Map.class, "an object", path, component);
        source.forEach((key, element) -> entries.put(key, convert(element, item, path + "." + key, component)));
        return Collections.unmodifiableMap(entries);
    }

    private static Object number(Object value, Class<?> type, String path, String component) {
        String expected = INTEGERS.contains(type) ? "an integer" : "a number";
        BigDecimal number = new BigDecimal(cast(value, Number.class, expected, path, component).toString());
        try {
            if (type == int.class || type == Integer.class) {
                return number.intValueExact();
            }
            if (type == long.class || type == Long.class) {
                return number.longValueExact();
            }
        } catch (ArithmeticException e) {
            throw mismatch(value, expected, path, component);
        }
        if (type == BigDecimal.class) {
            return number;
        }
        return number.doubleValue();
    }

    private static <T> T cast(Object value, Class<T> type, String expected, String path, String component) {
        if (!type.isInstance(value)) {
            throw mismatch(value, expected, path, component);
        }
        return type.cast(value);
    }

    private static IllegalArgumentException mismatch(Object value, String expected, String path, String component) {
        return new IllegalArgumentException(component + ": the variable \"" + path + "\" must be " + expected
                + ", but it is " + describe(value));
    }

    private static String describe(Object value) {
        if (value instanceof String) {
            return "a string";
        }
        if (value instanceof Number) {
            return "a number";
        }
        if (value instanceof List) {
            return "a list";
        }
        return value instanceof Map ? "an object" : String.valueOf(value);
    }

    private static Object create(Class<?> type, RecordComponent[] components, Object[] arguments) {
        try {
            Constructor<?> constructor = type.getDeclaredConstructor(
                    Arrays.stream(components).map(RecordComponent::getType).toArray(Class<?>[]::new));
            constructor.setAccessible(true);
            return constructor.newInstance(arguments);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            if (e.getCause() instanceof Error cause) {
                throw cause;
            }
            throw new IllegalStateException(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
