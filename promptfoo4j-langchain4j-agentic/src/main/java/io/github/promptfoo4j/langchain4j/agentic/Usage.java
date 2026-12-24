package io.github.promptfoo4j.langchain4j.agentic;

import dev.langchain4j.model.output.TokenUsage;
import io.github.promptfoo4j.core.ProviderResponse;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class Usage {

    private final List<TokenUsage> responses = new ArrayList<>();
    private final Set<String> models = new HashSet<>();

    synchronized void add(String model, TokenUsage usage) {
        models.add(model);
        responses.add(usage);
    }

    synchronized void report(ProviderResponse.Builder response, Pricing pricing) {
        if (responses.isEmpty() || !responses.stream().allMatch(Usage::isKnown)) {
            return;
        }
        int input = responses.stream().mapToInt(TokenUsage::inputTokenCount).sum();
        int output = responses.stream().mapToInt(TokenUsage::outputTokenCount).sum();
        response.inputTokens(input).outputTokens(output);
        // The declared prices are of one model.
        if (pricing != null && models.size() == 1) {
            response.cost(input * pricing.inputCost() + output * pricing.outputCost());
        }
    }

    private static boolean isKnown(TokenUsage usage) {
        return usage != null && usage.inputTokenCount() != null && usage.outputTokenCount() != null;
    }
}
