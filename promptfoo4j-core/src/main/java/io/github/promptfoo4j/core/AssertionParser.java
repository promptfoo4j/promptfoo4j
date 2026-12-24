package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class AssertionParser {

    private static final String INVERSE_PREFIX = "not-";
    private static final Set<String> VALUE_FILES = Set.of("txt", "json", "yaml", "yml");

    private AssertionParser() {}

    static List<AssertionSpec> parseAll(JsonNode list, String path) {
        List<AssertionSpec> assertions = new ArrayList<>();
        if (isAbsent(list)) {
            return assertions;
        }
        if (!list.isArray()) {
            throw ConfigException.at(path, "expected a list");
        }
        for (int i = 0; i < list.size(); i++) {
            assertions.add(parse(list.get(i), path + "[" + i + "]", true));
        }
        return assertions;
    }

    private static AssertionSpec parse(JsonNode node, String path, boolean allowSet) {
        String declared = node.path("type").asText("");
        if (declared.isEmpty()) {
            throw ConfigException.at(path, "\"type\" is required");
        }
        boolean inverse = declared.startsWith(INVERSE_PREFIX);
        AssertionType type = AssertionType.find(inverse ? declared.substring(INVERSE_PREFIX.length()) : declared)
                .filter(found -> found != AssertionType.ASSERT_SET || (allowSet && !inverse))
                .orElseThrow(() -> ConfigException.unsupported(path + ".type", declared));

        boolean isSet = type == AssertionType.ASSERT_SET;
        SupportedKeys.check(node, path, isSet ? SupportedKeys.ASSERTION_SET : SupportedKeys.ASSERTION);

        List<AssertionSpec> children = new ArrayList<>();
        if (isSet) {
            JsonNode nested = node.path("assert");
            for (int i = 0; i < nested.size(); i++) {
                children.add(parse(nested.get(i), path + ".assert[" + i + "]", false));
            }
        }
        AssertionSpec spec = new AssertionSpec(
                type,
                inverse,
                node.get("value"),
                number(node, "threshold", path),
                node.hasNonNull("weight") ? number(node, "weight", path) : 1,
                node.hasNonNull("metric") ? node.get("metric").asText() : null,
                List.copyOf(children));
        checkRequirements(spec, path);
        return spec;
    }

    private static void checkRequirements(AssertionSpec spec, String path) {
        if (spec.type().needsValue() && isAbsent(spec.value())) {
            throw ConfigException.at(path, "\"" + spec.typeName() + "\" requires a \"value\"");
        }
        boolean needsThreshold = spec.type() == AssertionType.LATENCY
                || (spec.type() == AssertionType.COST && !spec.isMeasurementOnly());
        if (needsThreshold && spec.threshold() == null) {
            throw ConfigException.at(path, "\"" + spec.typeName() + "\" requires a \"threshold\"");
        }
        if (spec.value() != null) {
            checkFileReference(spec.value(), path + ".value");
            spec.value().forEach(item -> checkFileReference(item, path + ".value"));
        }
    }

    private static void checkFileReference(JsonNode value, String path) {
        if (value.isTextual()
                && FileLoader.isReference(value.textValue())
                && !VALUE_FILES.contains(FileLoader.extension(value.textValue()))) {
            throw ConfigException.unsupported(path, value.textValue());
        }
    }

    static Double number(JsonNode node, String key, String path) {
        JsonNode value = node.get(key);
        if (isAbsent(value)) {
            return null;
        }
        if (!value.isNumber()) {
            throw ConfigException.at(path + "." + key, "expected a number");
        }
        return value.doubleValue();
    }

    static boolean isAbsent(JsonNode node) {
        return node == null || node.isNull() || node.isMissingNode();
    }
}
