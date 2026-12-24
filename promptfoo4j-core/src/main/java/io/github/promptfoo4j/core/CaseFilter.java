package io.github.promptfoo4j.core;

import java.util.List;

record CaseFilter(List<String> prompts, List<String> providers) {

    CaseFilter withDefaults(CaseFilter defaults) {
        return new CaseFilter(
                prompts != null ? prompts : defaults.prompts, providers != null ? providers : defaults.providers);
    }

    boolean accepts(Prompt prompt) {
        return matches(prompts, prompt.id().orElse(null), prompt.label());
    }

    boolean accepts(ProviderSpec provider) {
        return matches(providers, provider.id(), provider.label().orElse(null));
    }

    private static boolean matches(List<String> filters, String id, String label) {
        return filters == null || filters.stream().anyMatch(filter -> matches(filter, id) || matches(filter, label));
    }

    private static boolean matches(String filter, String name) {
        if (name == null) {
            return false;
        }
        String prefix = filter.endsWith("*") ? filter.substring(0, filter.length() - 1) : filter + ":";
        return name.equals(filter) || name.startsWith(prefix);
    }
}
