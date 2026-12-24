package io.github.promptfoo4j.core;

import java.util.List;
import java.util.Optional;

/** Outcome of one assertion. Immutable. */
public final class AssertionResult {

    private final AssertionSpec spec;
    private final String expected;
    private final String metric;
    private final boolean passed;
    private final double score;
    private final String reason;
    private final List<AssertionResult> children;

    private AssertionResult(
            AssertionSpec spec, String expected, String metric, Score score, List<AssertionResult> children) {
        this.spec = spec;
        this.expected = expected;
        this.metric = metric;
        this.passed = score.passed();
        this.score = score.value();
        this.reason = score.reason();
        this.children = List.copyOf(children);
    }

    static AssertionResult single(AssertionSpec spec, String expected, String metric, Score score) {
        // As in promptfoo, an assertion without weight only records its score. This does not apply to sets.
        Score recorded = spec.weight() == 0 ? new Score(true, score.value(), score.reason()) : score;
        return new AssertionResult(spec, expected, metric, recorded, List.of());
    }

    static AssertionResult set(AssertionSpec spec, String metric, List<AssertionResult> children) {
        return new AssertionResult(spec, null, metric, Score.of(children, spec.threshold()), children);
    }

    /** Type as declared, including the {@code not-} prefix. */
    public String type() {
        return spec.typeName();
    }

    /** Expected value after rendering, or the threshold; empty if the assertion has neither. */
    public Optional<String> expected() {
        return Optional.ofNullable(expected);
    }

    /** Declared metric name; empty if there is none. */
    public Optional<String> metric() {
        return Optional.ofNullable(metric);
    }

    public boolean passed() {
        return passed;
    }

    /** Score, between 0 and 1 except for assertions that only measure a value. */
    public double score() {
        return score;
    }

    /** Weight of this assertion in the aggregate score. */
    public double weight() {
        return spec.weight();
    }

    /** Explanation of the outcome. */
    public String reason() {
        return reason;
    }

    /** Results of the assertions in an {@code assert-set}; empty for other types. */
    public List<AssertionResult> children() {
        return children;
    }

    @Override
    public String toString() {
        return (passed ? "passed " : "failed ") + type() + ": " + reason;
    }
}
