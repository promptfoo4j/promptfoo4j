package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

final class Redactor {

    private static final Pattern SECRET_NAME =
            Pattern.compile("(api|access|private|secret)[_-]?key|(^|_)key$|token|secret|passw|credential",
                    Pattern.CASE_INSENSITIVE);
    private static final int MIN_LENGTH = 8;
    private static final String MASK = "[redacted]";

    // Longest first, so that a secret that contains another one is removed as a whole.
    private final Set<String> secrets =
            new TreeSet<>(Comparator.comparingInt(String::length).reversed().thenComparing(Comparator.naturalOrder()));

    Redactor(List<EvalCase> cases) {
        cases.stream().map(EvalCase::context).distinct().forEach(context -> collect(context.templates().env()));
        cases.stream().map(EvalCase::provider).distinct().forEach(provider -> collect(provider.config()));
    }

    private void collect(Map<?, ?> values) {
        values.forEach((name, value) -> {
            if (value instanceof Map<?, ?> nested) {
                collect(nested);
            } else if (value instanceof String text
                    && text.length() >= MIN_LENGTH
                    && SECRET_NAME.matcher(name.toString()).find()) {
                secrets.add(text);
            }
        });
    }

    JsonNode redact(JsonNode node) {
        if (node instanceof ObjectNode object) {
            object.properties().forEach(field -> field.setValue(redact(field.getValue())));
        } else if (node instanceof ArrayNode array) {
            for (int i = 0; i < array.size(); i++) {
                array.set(i, redact(array.get(i)));
            }
        } else if (node.isTextual()) {
            String text = node.textValue();
            for (String secret : secrets) {
                text = text.replace(secret, MASK);
            }
            return Json.MAPPER.getNodeFactory().textNode(text);
        }
        return node;
    }
}
