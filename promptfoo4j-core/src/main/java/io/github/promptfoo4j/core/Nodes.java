package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;

final class Nodes {

    private Nodes() {}

    static boolean isAbsent(JsonNode node) {
        return node == null || node.isNull() || node.isMissingNode();
    }

    static Double number(JsonNode object, String key, String path) {
        JsonNode value = object.get(key);
        if (isAbsent(value)) {
            return null;
        }
        if (!value.isNumber()) {
            throw ConfigException.at(path + "." + key, "expected a number");
        }
        return value.doubleValue();
    }

    static Integer positiveInteger(JsonNode object, String key, String path) {
        JsonNode value = object.get(key);
        if (isAbsent(value)) {
            return null;
        }
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 1) {
            throw ConfigException.at(path + "." + key, "expected a positive integer");
        }
        return value.intValue();
    }

    static Boolean flag(JsonNode object, String key, String path) {
        JsonNode value = object.get(key);
        if (isAbsent(value)) {
            return null;
        }
        if (!value.isBoolean()) {
            throw ConfigException.at(path + "." + key, "expected true or false");
        }
        return value.booleanValue();
    }

    static List<String> strings(JsonNode object, String key, String path) {
        JsonNode value = object.get(key);
        if (isAbsent(value)) {
            return null;
        }
        if (!value.isArray()) {
            throw ConfigException.at(path + "." + key, "expected a list");
        }
        List<String> values = new ArrayList<>();
        value.forEach(item -> values.add(item.asText()));
        return List.copyOf(values);
    }
}
