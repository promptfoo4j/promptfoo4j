package io.github.promptfoo4j.core;

import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.util.Optional;
import java.util.regex.Pattern;

record Verdict(boolean passed, double score, String reason) {

    private static final Pattern PASS = Pattern.compile("true|yes|pass|y|1", Pattern.CASE_INSENSITIVE);
    // Models often write line breaks, comments and trailing commas that strict JSON does not allow.
    private static final ObjectReader READER = JsonMapper.builder()
            .enable(JsonReadFeature.ALLOW_UNESCAPED_CONTROL_CHARS,
                    JsonReadFeature.ALLOW_TRAILING_COMMA,
                    JsonReadFeature.ALLOW_JAVA_COMMENTS)
            .disable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build()
            .readerFor(JsonNode.class);

    static Optional<Verdict> parse(String answer, Double threshold) {
        return findObject(answer).flatMap(json -> read(json, threshold));
    }

    Score toScore() {
        return new Score(passed, score, reason);
    }

    Score inverted() {
        return new Score(!passed, Math.max(0, Math.min(1, 1 - score)), reason);
    }

    private static Optional<JsonNode> findObject(String answer) {
        for (int start = answer.indexOf('{'); start >= 0; start = answer.indexOf('{', start + 1)) {
            try {
                return Optional.of(READER.readTree(answer.substring(start)));
            } catch (IOException e) {
                Optional<JsonNode> object = readYaml(balance(answer.substring(start)));
                if (object.isPresent()) {
                    return object;
                }
            }
        }
        return Optional.empty();
    }

    // As in promptfoo: YAML accepts names without quotes and single quotes, and answers can be cut before the end.
    private static Optional<JsonNode> readYaml(String text) {
        try {
            return Optional.of(FileLoader.parseYaml(text, "answer")).filter(JsonNode::isObject);
        } catch (ConfigException e) {
            return Optional.empty();
        }
    }

    private static String balance(String text) {
        int open = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '{') {
                open++;
            } else if (text.charAt(i) == '}' && --open == 0) {
                return text.substring(0, i + 1);
            }
        }
        return text + "}".repeat(open);
    }

    private static Optional<Verdict> read(JsonNode json, Double threshold) {
        JsonNode pass = json.get("pass");
        Double score = number(json.get("score"));
        if (Nodes.isAbsent(pass) && score == null) {
            return Optional.empty();
        }
        boolean declaredPass = Nodes.isAbsent(pass) ? threshold != null || score > 0 : isPass(pass);
        double value = score != null ? score : declaredPass ? 1 : 0;
        boolean belowThreshold = threshold != null && value < threshold;
        boolean passed = declaredPass && !belowThreshold;
        String reason = json.path("reason").asText("");
        if (reason.isEmpty()) {
            reason = passed
                    ? "Grading passed"
                    : declaredPass
                            ? "Score " + Json.number(value) + " below threshold " + Json.number(threshold)
                            : "Grading failed";
        }
        return Optional.of(new Verdict(passed, value, reason));
    }

    private static boolean isPass(JsonNode pass) {
        return PASS.matcher(Json.text(pass).strip()).matches();
    }

    private static Double number(JsonNode node) {
        if (node == null || !(node.isNumber() || node.isTextual())) {
            return null;
        }
        try {
            double value = Double.parseDouble(node.asText());
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
