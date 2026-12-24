package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;

record TestOptions(Integer repeat, Boolean disableVarExpansion, Boolean disableDefaultAsserts) {

    static TestOptions parse(JsonNode node, String path) {
        if (!Nodes.isAbsent(node)) {
            SupportedKeys.check(node, path, SupportedKeys.TEST_OPTIONS);
        }
        return new TestOptions(
                Nodes.positiveInteger(node, "repeat", path),
                Nodes.flag(node, "disableVarExpansion", path),
                Nodes.flag(node, "disableDefaultAsserts", path));
    }

    TestOptions withDefaults(TestOptions defaults) {
        return new TestOptions(
                repeat != null ? repeat : defaults.repeat,
                disableVarExpansion != null ? disableVarExpansion : defaults.disableVarExpansion,
                disableDefaultAsserts);
    }

    int repetitions() {
        return repeat == null ? 1 : repeat;
    }

    boolean expandsVars() {
        return !Boolean.TRUE.equals(disableVarExpansion);
    }

    boolean inheritsAssertions() {
        return !Boolean.TRUE.equals(disableDefaultAsserts);
    }
}
