package io.github.promptfoo4j.langchain4j;

import dev.langchain4j.model.output.TokenUsage;
import java.util.OptionalDouble;

record Pricing(double inputCost, double outputCost) {

    static Pricing read(ProviderOptions options) {
        Double input = read(options, "inputCost");
        Double output = read(options, "outputCost");
        if (input == null && output == null) {
            return null;
        }
        if (input == null || output == null) {
            throw options.incomplete("\"inputCost\" and \"outputCost\" must be declared together");
        }
        return new Pricing(input, output);
    }

    private static Double read(ProviderOptions options, String key) {
        Double cost = options.number(key);
        if (cost != null && cost < 0) {
            throw options.invalid(key, "a number that is not negative");
        }
        return cost;
    }

    OptionalDouble costOf(TokenUsage usage) {
        if (usage == null || usage.inputTokenCount() == null || usage.outputTokenCount() == null) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(usage.inputTokenCount() * inputCost + usage.outputTokenCount() * outputCost);
    }
}
