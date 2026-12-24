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
        CaseFilter filter,
        String providerOutput,
        TestOptions options) {

    static TestSpec empty() {
        return parse(Json.MAPPER.createObjectNode(), "", SupportedKeys.TEST);
    }

    static TestSpec parse(JsonNode node, String path, Set<String> supportedKeys) {
        SupportedKeys.check(node, path, supportedKeys);
        return new TestSpec(
                node.path("description").asText(null),
                parseVars(node.get("vars"), path + ".vars"),
                AssertionParser.parseAll(node.get("assert"), path + ".assert"),
                Nodes.number(node, "threshold", path),
                new CaseFilter(Nodes.strings(node, "prompts", path), Nodes.strings(node, "providers", path)),
                parseOutput(node.get("providerOutput")),
                TestOptions.parse(node.path("options"), path + ".options"));
    }

    TestSpec resolveGrading(List<ProviderSpec> declared, EvalContext context) {
        return new TestSpec(
                description,
                vars,
                assertions.stream()
                        .map(spec -> spec.mapGrading(grading -> grading.resolve(declared, context)))
                        .toList(),
                threshold,
                filter,
                providerOutput,
                options.withGrading(options.grading().resolve(declared, context)));
    }

    TestSpec withDefaults(TestSpec defaults) {
        Map<String, Object> allVars = new LinkedHashMap<>(defaults.vars);
        allVars.putAll(vars);
        List<AssertionSpec> allAssertions = new ArrayList<>();
        if (options.inheritsAssertions()) {
            allAssertions.addAll(defaults.assertions);
        }
        allAssertions.addAll(assertions);
        TestOptions allOptions = options.withDefaults(defaults.options);
        return new TestSpec(
                description,
                allVars,
                allAssertions.stream()
                        .map(spec -> spec.withGradingDefaults(allOptions.grading()))
                        .toList(),
                threshold != null ? threshold : defaults.threshold,
                filter.withDefaults(defaults.filter),
                providerOutput,
                allOptions);
    }

    private static Map<String, Object> parseVars(JsonNode node, String path) {
        if (Nodes.isAbsent(node)) {
            return Map.of();
        }
        if (!node.isObject()) {
            throw ConfigException.at(path, "loading vars from files is not supported by the Java engine");
        }
        return Json.toMap(node);
    }

    private static String parseOutput(JsonNode node) {
        // As in promptfoo, an empty text is the same as no output.
        if (Nodes.isAbsent(node) || node.isTextual() && node.textValue().isEmpty()) {
            return null;
        }
        return node.isTextual() ? node.textValue() : Json.write(node);
    }
}
