package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

final class PromptParser {

    private static final Pattern FILE_NAME = Pattern.compile("\\S+\\.(txt|md|json|ya?ml|j2|csv|js|cjs|mjs|ts|py)");
    private static final String SEPARATOR = "---";

    private final FileLoader files;

    PromptParser(FileLoader files) {
        this.files = files;
    }

    List<Prompt> parse(JsonNode node) {
        List<Prompt> prompts = new ArrayList<>();
        if (node != null && node.isTextual()) {
            prompts.addAll(parse(node.textValue(), null, null, "prompts"));
        } else if (node != null && node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                prompts.addAll(parseItem(node.get(i), "prompts[" + i + "]"));
            }
        } else if (node != null && node.isObject()) {
            throw ConfigException.at("prompts", "the map form is not supported by the Java engine; use a list");
        }
        if (prompts.isEmpty()) {
            throw ConfigException.at("prompts", "at least one prompt is required");
        }
        return prompts;
    }

    private List<Prompt> parseItem(JsonNode item, String path) {
        if (item.isTextual()) {
            return parse(item.textValue(), null, null, path);
        }
        SupportedKeys.check(item, path, SupportedKeys.PROMPT);
        String id = item.path("id").asText(null);
        String source = item.hasNonNull("raw") ? item.get("raw").asText() : id;
        if (source == null) {
            throw ConfigException.at(path, "\"id\" or \"raw\" is required");
        }
        return parse(source, id, item.path("label").asText(null), path);
    }

    private List<Prompt> parse(String source, String id, String label, String path) {
        if (!FileLoader.isReference(source)) {
            if (FILE_NAME.matcher(source).matches()) {
                throw ConfigException.at(path, "use " + FileLoader.PREFIX + source + " to load a prompt from a file");
            }
            return List.of(new Prompt(id, label != null ? label : source, source));
        }
        List<Prompt> prompts = new ArrayList<>();
        for (String reference : files.expand(source, path)) {
            String name = label != null ? label : reference.substring(FileLoader.PREFIX.length());
            List<String> templates = readTemplates(reference, path);
            for (int i = 0; i < templates.size(); i++) {
                prompts.add(new Prompt(id, templates.size() == 1 ? name : name + " #" + (i + 1), templates.get(i)));
            }
        }
        return prompts;
    }

    private List<String> readTemplates(String reference, String path) {
        return switch (FileLoader.extension(reference)) {
            case "txt" -> splitText(files.read(reference, path));
            case "json" -> List.of(readJson(reference, path));
            case "yaml", "yml" -> List.of(Json.write(files.readTree(reference, path)));
            default -> throw ConfigException.unsupported(path, reference);
        };
    }

    private String readJson(String reference, String path) {
        String text = files.read(reference, path);
        if (Json.parse(text).isEmpty()) {
            throw ConfigException.at(path, "invalid JSON in " + reference);
        }
        return text;
    }

    private static List<String> splitText(String text) {
        List<String> parts = new ArrayList<>();
        StringBuilder part = new StringBuilder();
        for (String line : text.split("\\r?\\n", -1)) {
            if (line.trim().equals(SEPARATOR)) {
                addPart(parts, part);
                part.setLength(0);
            } else {
                part.append(line).append('\n');
            }
        }
        addPart(parts, part);
        return parts;
    }

    private static void addPart(List<String> parts, StringBuilder part) {
        String text = part.toString().strip();
        if (!text.isEmpty()) {
            parts.add(text);
        }
    }
}
