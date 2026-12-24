package io.github.promptfoo4j.langchain4j.agentic;

import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.ProviderSpec;
import java.util.List;

record Pricing(double inputCost, double outputCost) {

    private static final List<String> OPTIONS = List.of("inputCost", "outputCost");

    static Pricing read(ProviderSpec spec) {
        String path = spec.path() + ".config";
        for (String key : spec.config().keySet()) {
            if (!OPTIONS.contains(key)) {
                throw ConfigException.unsupported(path + "." + key, key);
            }
        }
        if (spec.config().isEmpty()) {
            return null;
        }
        if (spec.config().size() < OPTIONS.size()) {
            throw ConfigException.at(path, "\"inputCost\" and \"outputCost\" must be declared together");
        }
        return new Pricing(cost(spec, "inputCost"), cost(spec, "outputCost"));
    }

    // {{ env.NAME }} gives the price as text.
    private static double cost(ProviderSpec spec, String key) {
        try {
            double cost = Double.parseDouble(String.valueOf(spec.config().get(key)));
            if (cost >= 0 && Double.isFinite(cost)) {
                return cost;
            }
        } catch (NumberFormatException e) {
            // Reported below, as any other invalid value.
        }
        throw ConfigException.at(spec.path() + ".config." + key, "expected a number that is not negative");
    }
}
