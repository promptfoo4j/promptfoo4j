package io.github.promptfoo4j.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class VarExpander {

    private final FileLoader files;

    VarExpander(FileLoader files) {
        this.files = files;
    }

    List<Map<String, Object>> expand(Map<String, Object> vars, String path) {
        List<Map<String, Object>> combinations = List.of(Map.of());
        for (Map.Entry<String, Object> var : vars.entrySet()) {
            List<?> values = valuesOf(var.getValue(), path + "." + var.getKey());
            List<Map<String, Object>> next = new ArrayList<>();
            for (Map<String, Object> combination : combinations) {
                for (Object value : values) {
                    Map<String, Object> extended = new LinkedHashMap<>(combination);
                    extended.put(var.getKey(), value);
                    next.add(extended);
                }
            }
            combinations = next;
        }
        return combinations;
    }

    private List<?> valuesOf(Object value, String path) {
        if (value instanceof String text && FileLoader.isReference(text)) {
            return files.expand(text, path);
        }
        if (value instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof String) {
            return list;
        }
        List<Object> single = new ArrayList<>();
        single.add(value);
        return single;
    }
}
