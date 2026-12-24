package io.github.promptfoo4j.core;

import java.util.Objects;

/**
 * Output of a provider.
 *
 * @param output       generated text
 * @param inputTokens  tokens in the prompt, or {@code null} if unknown
 * @param outputTokens tokens in the output, or {@code null} if unknown
 * @param cost         cost in US dollars, or {@code null} if unknown
 */
public record ProviderResponse(String output, Long inputTokens, Long outputTokens, Double cost) {

    public ProviderResponse {
        Objects.requireNonNull(output, "output");
    }

    /** Creates a response without usage information. */
    public static ProviderResponse of(String output) {
        return new ProviderResponse(output, null, null, null);
    }

    /** Returns a copy of this response with the given cost in US dollars. */
    public ProviderResponse withCost(double cost) {
        return new ProviderResponse(output, inputTokens, outputTokens, cost);
    }
}
