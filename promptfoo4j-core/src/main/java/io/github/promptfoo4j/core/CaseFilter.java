package io.github.promptfoo4j.core;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

record CaseFilter(List<String> prompts, List<String> providers) {

    CaseFilter withDefaults(CaseFilter defaults) {
        return new CaseFilter(
                prompts != null ? prompts : defaults.prompts, providers != null ? providers : defaults.providers);
    }

    void check(List<Prompt> allPrompts, List<ProviderSpec> allProviders, String path) {
        check(prompts, path + ".prompts", "prompt",
                filter -> allPrompts.stream().anyMatch(prompt -> matches(filter, prompt)),
                allPrompts.stream().flatMap(prompt -> Stream.of(prompt.id().orElse(null), prompt.label())));
        check(providers, path + ".providers", "provider",
                filter -> allProviders.stream().anyMatch(provider -> matches(filter, provider)),
                allProviders.stream().flatMap(provider -> Stream.of(provider.id(), provider.label().orElse(null))));
    }

    private static void check(
            List<String> filters, String path, String kind, Predicate<String> matchesAny, Stream<String> names) {
        if (filters == null) {
            return;
        }
        for (int i = 0; i < filters.size(); i++) {
            if (!matchesAny.test(filters.get(i))) {
                String available = names.filter(Objects::nonNull).distinct().collect(Collectors.joining(", "));
                throw ConfigException.at(
                        path + "[" + i + "]",
                        "\"" + filters.get(i) + "\" matches no " + kind + "; available: " + available);
            }
        }
    }

    boolean accepts(Prompt prompt) {
        return prompts == null || prompts.stream().anyMatch(filter -> matches(filter, prompt));
    }

    boolean accepts(ProviderSpec provider) {
        return providers == null || providers.stream().anyMatch(filter -> matches(filter, provider));
    }

    private static boolean matches(String filter, Prompt prompt) {
        return matches(filter, prompt.id().orElse(null)) || matches(filter, prompt.label());
    }

    private static boolean matches(String filter, ProviderSpec provider) {
        return matches(filter, provider.id()) || matches(filter, provider.label().orElse(null));
    }

    private static boolean matches(String filter, String name) {
        if (name == null) {
            return false;
        }
        String prefix = filter.endsWith("*") ? filter.substring(0, filter.length() - 1) : filter + ":";
        return name.equals(filter) || name.startsWith(prefix);
    }
}
