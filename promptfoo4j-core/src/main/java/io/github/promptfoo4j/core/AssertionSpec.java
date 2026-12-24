package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

record AssertionSpec(
        AssertionType type,
        boolean inverse,
        JsonNode value,
        Double threshold,
        double weight,
        String metric,
        List<AssertionSpec> children) {

    String typeName() {
        return (inverse ? "not-" : "") + type.id();
    }

    boolean isMeasurementOnly() {
        return metric != null && weight == 0 && !inverse;
    }
}
