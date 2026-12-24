package io.github.promptfoo4j.langchain4j;

import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.ProviderSpec;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class ProviderOptions {

    private static final int DEFAULT_TIMEOUT_MILLIS = 300_000;
    private static final Object ABSENT = new Object();

    private final ProviderSpec spec;
    private final Map<?, ?> values;
    private final String path;
    private final Set<Object> read = new HashSet<>();
    private final List<ProviderOptions> children = new ArrayList<>();

    ProviderOptions(ProviderSpec spec) {
        this(spec, spec.config(), spec.path() + ".config");
    }

    private ProviderOptions(ProviderSpec spec, Map<?, ?> values, String path) {
        this.spec = spec;
        this.values = values;
        this.path = path;
    }

    ApiKey apiKey(String defaultVariable) {
        String variable = text("apiKeyEnvar");
        read.add("apiKey");
        Object declared = values.get("apiKey");
        if (declared != null && !(declared instanceof String)) {
            throw invalid("apiKey", "a string");
        }
        return ApiKey.find((String) declared, variable != null ? variable : defaultVariable, spec);
    }

    String text(String key, String... variables) {
        Object value = get(key);
        if (value == ABSENT) {
            return env(variables);
        }
        if (!(value instanceof String text)) {
            throw invalid(key, "a string");
        }
        checkTemplate(text, key);
        return text;
    }

    Double number(String key, String... variables) {
        BigDecimal value = decimal(key, "a number", variables);
        return value == null ? null : value.doubleValue();
    }

    Integer integer(String key, String... variables) {
        BigDecimal value = decimal(key, "an integer", variables);
        try {
            return value == null ? null : value.intValueExact();
        } catch (ArithmeticException e) {
            throw invalid(key, "an integer");
        }
    }

    Boolean flag(String key) {
        Object value = get(key);
        if (value == ABSENT) {
            return null;
        }
        if (!(value instanceof Boolean flag)) {
            throw invalid(key, "true or false");
        }
        return flag;
    }

    List<String> texts(String key) {
        Object value = get(key);
        if (value == ABSENT) {
            return null;
        }
        if (!(value instanceof List<?> list) || !list.stream().allMatch(String.class::isInstance)) {
            throw invalid(key, "a list of strings");
        }
        List<String> texts = list.stream().map(String.class::cast).toList();
        texts.forEach(text -> checkTemplate(text, key));
        return texts;
    }

    Map<String, String> textMap(String key) {
        Map<String, Object> map = map(key);
        Map<String, String> texts = new LinkedHashMap<>();
        map.forEach((name, value) -> {
            if (value == null || value instanceof Map || value instanceof List) {
                throw invalid(key + "." + name, "a string");
            }
            texts.put(name, value.toString());
        });
        return texts;
    }

    Map<String, Object> map(String key) {
        Object value = get(key);
        if (value == ABSENT) {
            return Map.of();
        }
        if (!(value instanceof Map<?, ?> map)) {
            throw invalid(key, "an object");
        }
        checkTemplates(map, key);
        Map<String, Object> copy = new LinkedHashMap<>();
        map.forEach((name, item) -> copy.put(String.valueOf(name), item));
        return copy;
    }

    // A field that has its own option would be written twice in the request.
    Map<String, Object> extraFields(String key, Set<String> reserved) {
        Map<String, Object> fields = map(key);
        for (String name : fields.keySet()) {
            if (reserved.contains(name)) {
                throw ConfigException.unsupported(path(key + "." + name), name);
            }
        }
        return fields;
    }

    ProviderOptions child(String key) {
        ProviderOptions child = new ProviderOptions(spec, map(key), path(key));
        children.add(child);
        return child;
    }

    boolean has(String key) {
        return values.get(key) != null;
    }

    boolean isObject(String key) {
        return values.get(key) instanceof Map;
    }

    // LangChain4j returns the reasoning apart from the answer, and the output only has the answer.
    void rejectShowThinking() {
        if (Boolean.TRUE.equals(flag("showThinking"))) {
            throw ConfigException.unsupported(path("showThinking"), "showThinking: true");
        }
    }

    Duration timeout() {
        Integer millis = integer("", "REQUEST_TIMEOUT_MS");
        return Duration.ofMillis(millis == null ? DEFAULT_TIMEOUT_MILLIS : millis);
    }

    void rejectUnread() {
        for (Object key : values.keySet()) {
            if (!read.contains(key)) {
                throw ConfigException.unsupported(path(key.toString()), key.toString());
            }
        }
        children.forEach(ProviderOptions::rejectUnread);
    }

    ConfigException invalid(String key, String expected) {
        return ConfigException.at(path(key), "expected " + expected);
    }

    ConfigException incomplete(String message) {
        return ConfigException.at(path, message);
    }

    ConfigException unsupported(String key, String feature) {
        return ConfigException.unsupported(path(key), feature);
    }

    private String path(String key) {
        return path + "." + key;
    }

    private Object get(String key) {
        read.add(key);
        Object value = values.get(key);
        return value == null ? ABSENT : value;
    }

    private String env(String... variables) {
        for (String variable : variables) {
            String value = spec.env(variable).orElse("");
            if (!value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private BigDecimal decimal(String key, String expected, String... variables) {
        Object value = get(key);
        if (value != ABSENT && !(value instanceof Number) && !(value instanceof String)) {
            throw invalid(key, expected);
        }
        String text = value == ABSENT ? env(variables) : value.toString();
        try {
            return text == null ? null : new BigDecimal(text.strip());
        } catch (NumberFormatException e) {
            throw value == ABSENT
                    ? new ConfigException(
                            "Environment variable " + String.join(" or ", variables) + ": expected " + expected)
                    : invalid(key, expected);
        }
    }

    private void checkTemplates(Object value, String key) {
        if (value instanceof String text) {
            checkTemplate(text, key);
        } else if (value instanceof Map<?, ?> map) {
            map.forEach((name, item) -> checkTemplates(item, key + "." + name));
        } else if (value instanceof List<?> list) {
            list.forEach(item -> checkTemplates(item, key));
        }
    }

    // Any template that is still here would be sent to the model as it is.
    private void checkTemplate(String text, String key) {
        if (text.contains("{{")) {
            throw ConfigException.at(path(key), "only {{ env.NAME }}, with a variable that is set, is supported here");
        }
    }
}
