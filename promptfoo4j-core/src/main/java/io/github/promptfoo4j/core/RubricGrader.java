package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class RubricGrader {

    private static final String DEFAULT_PROMPT = readDefaultPrompt();

    private final Templates templates;
    private final Map<ProviderSpec, Provider> providers;

    RubricGrader(Templates templates, Map<ProviderSpec, Provider> providers) {
        this.templates = templates;
        this.providers = providers;
    }

    Score grade(AssertionSpec spec, JsonNode rubric, String output, Map<String, Object> vars) throws Exception {
        ProviderSpec judge = spec.grading().judge().spec();
        String template = spec.grading().rubricPrompt() == null ? DEFAULT_PROMPT : spec.grading().rubricPrompt();
        Map<String, Object> promptVars = promptVars(rubric, output, vars);
        String prompt = templates.renderRubricPrompt(template, promptVars);
        String answer = call(judge, ProviderRequest.of(prompt, promptVars));
        Verdict verdict = Verdict.parse(answer, spec.threshold())
                .orElseThrow(() -> new JudgeException(
                        judge, "expected a JSON object with \"pass\" or \"score\", but the answer was: " + answer,
                        null));
        return spec.inverse() ? verdict.inverted() : verdict.toScore();
    }

    private String call(ProviderSpec judge, ProviderRequest request) throws Exception {
        ProviderResponse response;
        try {
            response = providers.get(judge).call(request);
        } catch (InterruptedException e) {
            throw e;
        } catch (Exception e) {
            throw new JudgeException(judge, e.getMessage(), e);
        }
        if (response == null) {
            throw new JudgeException(judge, "the provider returned null", null);
        }
        return response.output();
    }

    private static Map<String, Object> promptVars(JsonNode rubric, String output, Map<String, Object> vars) {
        Map<String, Object> all = new LinkedHashMap<>(vars);
        all.put("output", Json.parse(output).filter(JsonNode::isContainerNode).map(Json::toJava).orElse(output));
        all.put("rubric", Nodes.isAbsent(rubric) ? "" : Json.toJava(rubric));
        all.replaceAll((name, value) -> value instanceof List<?> list
                ? list.stream().map(RubricGrader::writeObject).toList()
                : writeObject(value));
        return all;
    }

    // As in promptfoo, objects reach the judge as JSON.
    private static Object writeObject(Object value) {
        return value instanceof Map ? Json.write(value) : value;
    }

    private static String readDefaultPrompt() {
        try (InputStream resource = RubricGrader.class.getResourceAsStream("llm-rubric-prompt.json")) {
            return new String(resource.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
