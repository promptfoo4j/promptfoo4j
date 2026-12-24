package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.function.UnaryOperator;

record AssertionSpec(
        AssertionType type,
        boolean inverse,
        JsonNode value,
        Double threshold,
        double weight,
        String metric,
        Grading grading,
        List<AssertionSpec> children) {

    AssertionSpec mapGrading(UnaryOperator<Grading> change) {
        return new AssertionSpec(
                type,
                inverse,
                value,
                threshold,
                weight,
                metric,
                grading == null ? null : change.apply(grading),
                children.stream().map(child -> child.mapGrading(change)).toList());
    }

    AssertionSpec withGradingDefaults(Grading defaults) {
        AssertionSpec spec = mapGrading(own -> own.withDefaults(defaults));
        spec.checkGrading();
        return spec;
    }

    private void checkGrading() {
        children.forEach(AssertionSpec::checkGrading);
        if (grading == null) {
            return;
        }
        if (grading.judge() == null) {
            throw ConfigException.at(
                    grading.path(),
                    "\"" + typeName() + "\" requires a judge; set \"provider\" in the assertion, or in \"options\" of"
                            + " the test case or of \"defaultTest\"");
        }
        if (Nodes.isAbsent(value) && grading.rubricPrompt() == null) {
            throw ConfigException.at(grading.path(), "\"" + typeName() + "\" requires a \"value\"");
        }
    }

    String typeName() {
        return (inverse ? "not-" : "") + type.id();
    }

    boolean isMeasurementOnly() {
        return metric != null && weight == 0 && !inverse;
    }
}
