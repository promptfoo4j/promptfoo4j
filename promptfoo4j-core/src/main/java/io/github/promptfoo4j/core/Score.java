package io.github.promptfoo4j.core;

import java.util.List;
import java.util.Locale;

record Score(boolean passed, double value, String reason) {

    static Score of(List<AssertionResult> results, Double threshold) {
        double total = 0;
        double weights = 0;
        String failure = null;
        for (AssertionResult result : results) {
            total += result.score() * result.weight();
            weights += result.weight();
            if (!result.passed()) {
                failure = result.reason();
            }
        }
        if (!Double.isFinite(total) || !Double.isFinite(weights)) {
            return new Score(false, 0, "Assertion scores and weights must be finite");
        }
        double value = weights > 0 ? total / weights : 0;
        if (threshold == null) {
            return new Score(failure == null, value, failure == null ? "All assertions passed" : failure);
        }
        // As in promptfoo, a threshold overrides the outcome of individual assertions.
        boolean passed = value >= threshold;
        String reason = String.format(
                Locale.ROOT, "Aggregate score %.2f %s %s threshold", value, passed ? "≥" : "<", Json.number(threshold));
        return new Score(passed, value, reason);
    }
}
