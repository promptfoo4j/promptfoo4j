package io.github.promptfoo4j.core;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;

/** Outcome of running one {@link EvalCase}. Immutable. */
public final class EvalResult {

    private final EvalCase evalCase;
    private final String prompt;
    private final ProviderResponse response;
    private final Duration latency;
    private final List<AssertionResult> assertions;
    private final Score score;
    private final EvalExecutionException error;

    private EvalResult(
            EvalCase evalCase,
            String prompt,
            ProviderResponse response,
            Duration latency,
            List<AssertionResult> assertions,
            Score score,
            EvalExecutionException error) {
        this.evalCase = evalCase;
        this.prompt = prompt;
        this.response = response;
        this.latency = latency;
        this.assertions = assertions;
        this.score = score;
        this.error = error;
    }

    static EvalResult completed(
            EvalCase evalCase,
            String prompt,
            ProviderResponse response,
            Duration latency,
            List<AssertionResult> assertions,
            Score score) {
        return new EvalResult(evalCase, prompt, response, latency, List.copyOf(assertions), score, null);
    }

    static EvalResult failed(EvalCase evalCase, EvalExecutionException error) {
        return new EvalResult(evalCase, null, null, null, List.of(), null, error);
    }

    public EvalCase evalCase() {
        return evalCase;
    }

    /** Whether the evaluation completed and met its assertions. */
    public boolean passed() {
        return error == null && score.passed();
    }

    /** Whether the evaluation could not be completed. */
    public boolean hasError() {
        return error != null;
    }

    /** Why the evaluation could not be completed; empty if it was. */
    public Optional<EvalExecutionException> error() {
        return Optional.ofNullable(error);
    }

    /**
     * Rendered prompt.
     *
     * @throws EvalExecutionException if the evaluation could not be completed
     */
    public String prompt() {
        requireCompleted();
        return prompt;
    }

    /**
     * Provider output.
     *
     * @throws EvalExecutionException if the evaluation could not be completed
     */
    public String output() {
        requireCompleted();
        return response.output();
    }

    /**
     * Aggregate score.
     *
     * @throws EvalExecutionException if the evaluation could not be completed
     */
    public double score() {
        requireCompleted();
        return score.value();
    }

    /**
     * Time taken by the provider.
     *
     * @throws EvalExecutionException if the evaluation could not be completed
     */
    public Duration latency() {
        requireCompleted();
        return latency;
    }

    /**
     * Cost in US dollars; empty if the provider did not report it.
     *
     * @throws EvalExecutionException if the evaluation could not be completed
     */
    public OptionalDouble cost() {
        requireCompleted();
        return response.cost();
    }

    /**
     * Results of the declared assertions, in order.
     *
     * @throws EvalExecutionException if the evaluation could not be completed
     */
    public List<AssertionResult> assertions() {
        requireCompleted();
        return assertions;
    }

    /**
     * Fails unless the evaluation passed.
     *
     * @throws AssertionError         if the declared assertions were not met
     * @throws EvalExecutionException if the evaluation could not be completed
     */
    public void assertPassed() {
        requireCompleted();
        if (!score.passed()) {
            throw new AssertionError(describeFailure());
        }
    }

    String reason() {
        requireCompleted();
        return score.reason();
    }

    private void requireCompleted() {
        if (error != null) {
            throw error;
        }
    }

    private String describeFailure() {
        StringBuilder text = new StringBuilder(score.reason());
        appendAssertions(text, assertions, "  ");
        return text.append("\nOutput: ").append(response.output()).toString();
    }

    private static void appendAssertions(StringBuilder text, List<AssertionResult> results, String indent) {
        for (AssertionResult result : results) {
            text.append('\n').append(indent).append(result.passed() ? "✓ " : "✗ ").append(result.type());
            result.expected().ifPresent(expected -> text.append(' ').append(expected));
            text.append(String.format(Locale.ROOT, "  %.2f", result.score()));
            if (!result.passed()) {
                text.append("  ").append(result.reason());
            }
            appendAssertions(text, result.children(), indent + "  ");
        }
    }
}
