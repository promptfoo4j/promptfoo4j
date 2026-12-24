package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

record TestSpec(
        String description,
        Map<String, Object> vars,
        List<AssertionSpec> assertions,
        Double threshold,
        List<String> providers,
        List<String> prompts,
        String providerOutput,
        Integer repeat,
        Boolean disableVarExpansion,
        Boolean disableDefaultAsserts) {

    static final TestSpec EMPTY = new TestSpec(null, Map.of(), List.of(), null, null, null, null, null, null, null);

    static TestSpec parse(JsonNode node, String path, Set<String> supportedKeys) {
        SupportedKeys.check(node, path, supportedKeys);
        JsonNode options = node.path("options");
        if (!AssertionParser.isAbsent(options)) {
            SupportedKeys.check(options, path + ".options", SupportedKeys.TEST_OPTIONS);
        }
        return new TestSpec(
                node.path("description").asText(null),
                parseVars(node.get("vars"), path + ".vars"),
                AssertionParser.parseAll(node.get("assert"), path + ".assert"),
                AssertionParser.number(node, "threshold", path),
                strings(node.get("providers"), path + ".providers"),
                strings(node.get("prompts"), path + ".prompts"),
                providerOutput(node.get("providerOutput")),
                repeat(options.get("repeat"), path + ".options.repeat"),
                flag(options.get("disableVarExpansion"), path + ".options.disableVarExpansion"),
                flag(options.get("disableDefaultAsserts"), path + ".options.disableDefaultAsserts"));
    }

    TestSpec withDefaults(TestSpec defaults) {
        Map<String, Object> allVars = new LinkedHashMap<>(defaults.vars);
        allVars.putAll(vars);
        List<AssertionSpec> allAssertions = new ArrayList<>();
        if (!Boolean.TRUE.equals(disableDefaultAsserts)) {
            allAssertions.addAll(defaults.assertions);
        }
        allAssertions.addAll(assertions);
        return new TestSpec(
                description,
                allVars,
                allAssertions,
                threshold != null ? threshold : defaults.threshold,
                providers != null ? providers : defaults.providers,
                prompts != null ? prompts : defaults.prompts,
                providerOutput,
                repeat != null ? repeat : defaults.repeat,
                disableVarExpansion != null ? disableVarExpansion : defaults.disableVarExpansion,
                disableDefaultAsserts);
    }

    int repetitions() {
        return repeat == null ? 1 : repeat;
    }

    private static Map<String, Object> parseVars(JsonNode node, String path) {
        if (AssertionParser.isAbsent(node)) {
            return Map.of();
        }
        if (!node.isObject()) {
            throw ConfigException.at(path, "loading vars from files is not supported by the Java engine");
        }
        return Json.toMap(node);
    }

    private static String providerOutput(JsonNode node) {
        return AssertionParser.isAbsent(node) ? null : node.isTextual() ? node.textValue() : Json.write(node);
    }

    private static List<String> strings(JsonNode node, String path) {
        if (AssertionParser.isAbsent(node)) {
            return null;
        }
        if (!node.isArray()) {
            throw ConfigException.at(path, "expected a list");
        }
        List<String> values = new ArrayList<>();
        node.forEach(item -> values.add(item.asText()));
        return values;
    }

    private static Integer repeat(JsonNode node, String path) {
        if (AssertionParser.isAbsent(node)) {
            return null;
        }
        if (!node.isIntegralNumber() || !node.canConvertToInt() || node.intValue() < 1) {
            throw ConfigException.at(path, "expected a positive integer");
        }
        return node.intValue();
    }

    private static Boolean flag(JsonNode node, String path) {
        if (AssertionParser.isAbsent(node)) {
            return null;
        }
        if (!node.isBoolean()) {
            throw ConfigException.at(path, "expected true or false");
        }
        return node.booleanValue();
    }
}
