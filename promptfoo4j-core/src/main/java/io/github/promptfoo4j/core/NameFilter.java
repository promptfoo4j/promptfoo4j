package io.github.promptfoo4j.core;

import java.util.List;

final class NameFilter {

    private NameFilter() {}

    static boolean matches(List<String> filters, String id, String label) {
        return filters == null
                || filters.stream().anyMatch(filter -> matches(filter, id) || matches(filter, label));
    }

    private static boolean matches(String filter, String name) {
        if (name == null) {
            return false;
        }
        String prefix = filter.endsWith("*") ? filter.substring(0, filter.length() - 1) : filter + ":";
        return name.equals(filter) || name.startsWith(prefix);
    }
}
