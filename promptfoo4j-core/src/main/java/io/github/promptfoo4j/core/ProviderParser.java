package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class ProviderParser {

    private ProviderParser() {}

    static List<ProviderSpec> parse(JsonNode node) {
        List<ProviderSpec> providers = new ArrayList<>();
        if (node != null && node.isTextual()) {
            providers.add(parseItem(node, "providers"));
        } else if (node != null && node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                providers.add(parseItem(node.get(i), "providers[" + i + "]"));
            }
        }
        if (providers.isEmpty()) {
            throw ConfigException.at("providers", "at least one provider is required");
        }
        return providers;
    }

    static ProviderSpec parseItem(JsonNode item, String path) {
        if (item.isTextual()) {
            return new ProviderSpec(item.textValue(), null, Map.of(), path);
        }
        SupportedKeys.check(item, path, SupportedKeys.PROVIDER);
        if (!item.path("id").isTextual()) {
            throw ConfigException.at(path, "\"id\" is required");
        }
        Map<String, Object> config = item.hasNonNull("config") ? Json.toMap(item.get("config")) : Map.of();
        return new ProviderSpec(item.get("id").textValue(), item.path("label").asText(null), config, path);
    }
}
