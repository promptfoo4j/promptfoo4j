package io.github.promptfoo4j.core;

import java.util.List;

/**
 * Outcome of one assertion.
 *
 * @param type     type as declared, including the {@code not-} prefix
 * @param expected expected value after rendering, or {@code null}
 * @param passed   whether the assertion passed
 * @param score    score between 0 and 1 for most types
 * @param weight   weight in the aggregate score
 * @param reason   explanation of the outcome
 * @param metric   declared metric name, or {@code null}
 * @param children results of the assertions in an {@code assert-set}
 */
public record AssertionResult(
        String type,
        String expected,
        boolean passed,
        double score,
        double weight,
        String reason,
        String metric,
        List<AssertionResult> children) {}
