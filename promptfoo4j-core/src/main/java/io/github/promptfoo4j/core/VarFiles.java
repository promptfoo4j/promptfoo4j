package io.github.promptfoo4j.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

final class VarFiles {

    private static final Set<String> TEXT_FILES = Set.of("txt", "md", "json", "csv", "html", "xml");

    private VarFiles() {}

    static void check(Object value, String path) {
        if (value instanceof String text
                && FileLoader.isReference(text)
                && !isYaml(text)
                && !TEXT_FILES.contains(FileLoader.extension(text))) {
            throw ConfigException.unsupported(path, text);
        }
    }

    static Map<String, Object> load(Map<String, Object> vars, FileLoader files) {
        Map<String, Object> loaded = new LinkedHashMap<>(vars);
        loaded.replaceAll((name, value) -> {
            if (!(value instanceof String text)) {
                return value;
            }
            String content = FileLoader.isReference(text) ? read(text, files, "vars." + name) : text;
            return content.endsWith("\n") ? content.substring(0, content.length() - 1) : content;
        });
        return loaded;
    }

    private static String read(String reference, FileLoader files, String path) {
        return isYaml(reference)
                ? Json.write(files.readTree(reference, path))
                : files.read(reference, path).strip();
    }

    private static boolean isYaml(String reference) {
        String extension = FileLoader.extension(reference);
        return extension.equals("yaml") || extension.equals("yml");
    }
}
