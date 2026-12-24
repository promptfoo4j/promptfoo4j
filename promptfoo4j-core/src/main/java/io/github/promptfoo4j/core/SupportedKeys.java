package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Iterator;
import java.util.Set;

final class SupportedKeys {

    static final Set<String> ROOT = Set.of(
            "description", "prompts", "providers", "tests", "defaultTest", "env", "tags", "metadata");
    static final Set<String> ROOT_WITHOUT_EFFECT = Set.of("outputPath", "sharing", "writeLatestResults");
    static final Set<String> PROMPT = Set.of("id", "label", "raw");
    static final Set<String> PROVIDER = Set.of("id", "label", "config");
    static final Set<String> DEFAULT_TEST =
            Set.of("vars", "assert", "threshold", "providers", "prompts", "options", "metadata");
    static final Set<String> TEST = Set.of(
            "description",
            "vars",
            "assert",
            "threshold",
            "providers",
            "prompts",
            "providerOutput",
            "options",
            "metadata");
    static final Set<String> TEST_OPTIONS = 
            Set.of("repeat", "disableVarExpansion", "disableDefaultAsserts", "provider", "rubricPrompt");
    static final Set<String> ASSERTION = Set.of("type", "value", "threshold", "weight", "metric");
    static final Set<String> GRADED_ASSERTION =
            Set.of("type", "value", "threshold", "weight", "metric", "provider", "rubricPrompt");
    static final Set<String> ASSERTION_SET = Set.of("type", "assert", "threshold", "weight", "metric");

    private SupportedKeys() {}

    static void check(JsonNode object, String path, Set<String> supported) {
        if (!object.isObject()) {
            throw ConfigException.at(path, "expected an object");
        }
        for (Iterator<String> names = object.fieldNames(); names.hasNext(); ) {
            String name = names.next();
            if (!supported.contains(name)) {
                throw ConfigException.unsupported(path.isEmpty() ? name : path + "." + name, name);
            }
        }
    }
}
