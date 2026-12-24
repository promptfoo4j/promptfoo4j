package io.github.promptfoo4j.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;

final class Json {

    static final ObjectMapper MAPPER =
            new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    private Json() {}

    static String pretty(JsonNode node) {
        return stringify(node, "  ");
    }

    // Same result as JavaScript's JSON.stringify(value, null, indent).
    static String stringify(JsonNode node, String indent) {
        StringBuilder text = new StringBuilder();
        stringify(node, indent, indent.isEmpty() ? "" : "\n", text);
        return text.toString();
    }

    private static void stringify(JsonNode node, String indent, String lineBreak, StringBuilder text) {
        if (!node.isContainerNode()) {
            text.append(node.isNumber() ? text(node) : write(node));
            return;
        }
        String itemBreak = lineBreak + indent;
        String separator = "";
        text.append(node.isArray() ? '[' : '{');
        if (node.isArray()) {
            for (JsonNode item : node) {
                text.append(separator).append(itemBreak);
                stringify(item, indent, itemBreak, text);
                separator = ",";
            }
        } else {
            for (Map.Entry<String, JsonNode> field : node.properties()) {
                text.append(separator).append(itemBreak).append(write(field.getKey()));
                text.append(indent.isEmpty() ? ":" : ": ");
                stringify(field.getValue(), indent, itemBreak, text);
                separator = ",";
            }
        }
        text.append(node.isEmpty() ? "" : lineBreak).append(node.isArray() ? ']' : '}');
    }

    static Optional<JsonNode> parse(String text) {
        try {
            JsonNode node = MAPPER.readTree(text);
            return node == null || node.isMissingNode() ? Optional.empty() : Optional.of(node);
        } catch (JsonProcessingException e) {
            return Optional.empty();
        }
    }

    static String write(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    static Object toJava(JsonNode node) {
        return MAPPER.convertValue(node, Object.class);
    }

    static Map<String, Object> toMap(JsonNode node) {
        return MAPPER.convertValue(node, new TypeReference<>() {});
    }

    // Matches JavaScript's String(value), which promptfoo relies on: 5.0 becomes "5".
    static String text(JsonNode node) {
        if (node.isNumber()) {
            return number(node.decimalValue());
        }
        return node.isValueNode() ? node.asText() : write(node);
    }

    static String number(double value) {
        return number(BigDecimal.valueOf(value));
    }

    private static String number(BigDecimal value) {
        return value.signum() == 0 ? "0" : value.stripTrailingZeros().toPlainString();
    }

    static boolean deepEquals(JsonNode a, JsonNode b) {
        if (a.isNumber() && b.isNumber()) {
            return a.decimalValue().compareTo(b.decimalValue()) == 0;
        }
        if (a.isArray() && b.isArray()) {
            return arrayEquals(a, b);
        }
        if (a.isObject() && b.isObject()) {
            return objectEquals((ObjectNode) a, (ObjectNode) b);
        }
        return a.equals(b);
    }

    private static boolean arrayEquals(JsonNode a, JsonNode b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (!deepEquals(a.get(i), b.get(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean objectEquals(ObjectNode a, ObjectNode b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (Iterator<Map.Entry<String, JsonNode>> fields = a.fields(); fields.hasNext(); ) {
            Map.Entry<String, JsonNode> field = fields.next();
            JsonNode other = b.get(field.getKey());
            if (other == null || !deepEquals(field.getValue(), other)) {
                return false;
            }
        }
        return true;
    }
}
