package io.github.promptfoo4j.core;

import java.util.Objects;
import java.util.OptionalDouble;
import java.util.OptionalLong;

/** Output of a provider. Immutable. */
public final class ProviderResponse {

    private final String output;
    private final OptionalLong inputTokens;
    private final OptionalLong outputTokens;
    private final OptionalDouble cost;

    private ProviderResponse(Builder builder) {
        output = builder.output;
        inputTokens = builder.inputTokens;
        outputTokens = builder.outputTokens;
        cost = builder.cost;
    }

    /** Creates a response without usage information. */
    public static ProviderResponse of(String output) {
        return builder(output).build();
    }

    /** Starts a response with the generated text. */
    public static Builder builder(String output) {
        return new Builder(output);
    }

    /** Generated text. */
    public String output() {
        return output;
    }

    /** Tokens in the prompt; empty if unknown. */
    public OptionalLong inputTokens() {
        return inputTokens;
    }

    /** Tokens in the output; empty if unknown. */
    public OptionalLong outputTokens() {
        return outputTokens;
    }

    /** Cost in US dollars; empty if unknown. */
    public OptionalDouble cost() {
        return cost;
    }

    /** Builds a {@link ProviderResponse}. Not thread-safe. */
    public static final class Builder {

        private final String output;
        private OptionalLong inputTokens = OptionalLong.empty();
        private OptionalLong outputTokens = OptionalLong.empty();
        private OptionalDouble cost = OptionalDouble.empty();

        private Builder(String output) {
            this.output = Objects.requireNonNull(output, "output");
        }

        /**
         * Sets the number of tokens in the prompt.
         *
         * @throws IllegalArgumentException if the number is negative
         */
        public Builder inputTokens(long tokens) {
            inputTokens = OptionalLong.of(requireTokens(tokens));
            return this;
        }

        /**
         * Sets the number of tokens in the output.
         *
         * @throws IllegalArgumentException if the number is negative
         */
        public Builder outputTokens(long tokens) {
            outputTokens = OptionalLong.of(requireTokens(tokens));
            return this;
        }

        /**
         * Sets the cost in US dollars.
         *
         * @throws IllegalArgumentException if the cost is negative or not finite
         */
        public Builder cost(double dollars) {
            if (!Double.isFinite(dollars) || dollars < 0) {
                throw new IllegalArgumentException("Cost must be finite and not negative: " + dollars);
            }
            cost = OptionalDouble.of(dollars);
            return this;
        }

        public ProviderResponse build() {
            return new ProviderResponse(this);
        }

        private static long requireTokens(long tokens) {
            if (tokens < 0) {
                throw new IllegalArgumentException("Tokens must not be negative: " + tokens);
            }
            return tokens;
        }
    }
}
