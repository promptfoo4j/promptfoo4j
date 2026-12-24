package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

record Judge(ProviderSpec spec, boolean isReference) {

    static Judge parse(JsonNode node, String path) {
        return Nodes.isAbsent(node) ? null : new Judge(ProviderParser.parseItem(node, path), node.isTextual());
    }

    Judge resolve(List<ProviderSpec> declared, Templates templates) {
        ProviderSpec resolved = spec.resolve(templates);
        return new Judge(isReference ? findDeclared(declared, resolved) : resolved, false);
    }

    // As in promptfoo, identifiers have priority over labels, and the last of equal identifiers wins.
    private static ProviderSpec findDeclared(List<ProviderSpec> declared, ProviderSpec reference) {
        String name = reference.id();
        return declared.stream()
                .filter(provider -> provider.id().equals(name))
                .reduce((first, second) -> second)
                .or(() -> declared.stream()
                        .filter(provider -> provider.label().filter(name::equals).isPresent())
                        .findFirst())
                .orElse(reference);
    }
}
