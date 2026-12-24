package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Set;

record Grading(Judge judge, String rubricPrompt, String path) {

    private static final Set<String> PROMPT_FILES = Set.of("txt", "md", "json", "yaml", "yml");

    static Grading parse(JsonNode node, String path) {
        return new Grading(
                Judge.parse(node.get("provider"), path + ".provider"),
                parsePrompt(node.get("rubricPrompt"), path + ".rubricPrompt"),
                path);
    }

    private static String parsePrompt(JsonNode node, String path) {
        if (Nodes.isAbsent(node) || (node.isContainerNode() && node.isEmpty())) {
            return null;
        }
        if (!node.isTextual()) {
            return Json.write(node);
        }
        String text = node.textValue();
        if (FileLoader.isReference(text) && !PROMPT_FILES.contains(FileLoader.extension(text))) {
            throw ConfigException.unsupported(path, text);
        }
        return text.isEmpty() ? null : text;
    }

    Grading resolve(List<ProviderSpec> declared, EvalContext context) {
        String prompt = rubricPrompt != null && FileLoader.isReference(rubricPrompt)
                ? context.files().read(rubricPrompt, path + ".rubricPrompt")
                : rubricPrompt;
        return new Grading(judge == null ? null : judge.resolve(declared, context.templates()), prompt, path);
    }

    Grading withDefaults(Grading defaults) {
        return new Grading(
                judge != null ? judge : defaults.judge,
                rubricPrompt != null ? rubricPrompt : defaults.rubricPrompt,
                path);
    }
}
