package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hubspot.jinjava.Jinjava;
import com.hubspot.jinjava.JinjavaConfig;
import com.hubspot.jinjava.interpret.RenderResult;
import com.hubspot.jinjava.interpret.TemplateError;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Templates {

    private static final Pattern REFERENCE = Pattern.compile("\\{\\{\\s*(\\w+)\\s*}}");
    private static final Pattern REFERENCE_ROOT = Pattern.compile("\\{\\{\\s*([A-Za-z_]\\w*)");
    private static final Pattern UNCLOSED_TAG =
            Pattern.compile("\\{%[^%]*$|\\{\\{[^}]*$|\\{#[^#]*$", Pattern.MULTILINE);
    private static final Pattern RAW_BLOCK =
            Pattern.compile("\\{%\\s*raw\\s*%}.*\\{%\\s*endraw\\s*%}", Pattern.DOTALL);
    private static final int MAX_REFERENCE_PASSES = 5;

    // Nested interpretation would execute template syntax found in LLM or user-provided values.
    private final Jinjava engine =
            new Jinjava(JinjavaConfig.newBuilder().withNestedInterpretationEnabled(false).build());
    private final Map<String, String> env;

    Templates(Map<String, String> envOverrides) {
        env = new HashMap<>(System.getenv());
        env.putAll(envOverrides);
    }

    String render(String template, Map<String, Object> vars) {
        if (hasUnclosedTag(template)) {
            return template;
        }
        Map<String, Object> scope = new HashMap<>(vars);
        scope.put("env", env);
        RenderResult result = engine.renderForResult(template, scope);
        if (!result.getErrors().isEmpty()) {
            TemplateError error = result.getErrors().get(0);
            throw new IllegalArgumentException("Cannot render template: " + error.getMessage(), error.getException());
        }
        return result.getOutput();
    }

    JsonNode render(JsonNode node, Map<String, Object> vars) {
        if (node.isTextual()) {
            return Json.MAPPER.getNodeFactory().textNode(render(node.textValue(), vars));
        }
        if (node.isArray()) {
            ArrayNode array = Json.MAPPER.createArrayNode();
            node.forEach(item -> array.add(render(item, vars)));
            return array;
        }
        if (node.isObject()) {
            ObjectNode object = Json.MAPPER.createObjectNode();
            node.fields().forEachRemaining(field ->
                    object.set(field.getKey(), render(field.getValue(), vars)));
            return object;
        }
        return node;
    }

    String renderPrompt(String raw, Map<String, Object> vars) {
        JsonNode json = Json.parse(raw).orElse(null);
        if (json != null) {
            return Json.pretty(render(json, vars));
        }
        return render(raw, renderVars(vars));
    }

    Map<String, Object> resolveReferences(Map<String, Object> vars) {
        Map<String, Object> resolved = new LinkedHashMap<>(vars);
        boolean changed = true;
        for (int pass = 0; changed && pass < MAX_REFERENCE_PASSES; pass++) {
            changed = false;
            for (Map.Entry<String, Object> entry : resolved.entrySet()) {
                if (entry.getValue() instanceof String text) {
                    Matcher matcher = REFERENCE.matcher(text);
                    if (matcher.find() && resolved.get(matcher.group(1)) != null) {
                        String value = asText(resolved.get(matcher.group(1)));
                        entry.setValue(text.substring(0, matcher.start()) + value + text.substring(matcher.end()));
                        changed = true;
                    }
                }
            }
        }
        return resolved;
    }

    private Map<String, Object> renderVars(Map<String, Object> vars) {
        Map<String, Object> rendered = new LinkedHashMap<>(vars);
        rendered.replaceAll((name, value) ->
                value instanceof String text && !referencesMissingVariable(text, vars) ? render(text, vars) : value);
        return rendered;
    }

    private static boolean referencesMissingVariable(String text, Map<String, Object> vars) {
        return REFERENCE_ROOT.matcher(text)
                .results()
                .map(match -> match.group(1))
                .anyMatch(name -> !name.equals("env") && vars.get(name) == null);
    }

    private static boolean hasUnclosedTag(String template) {
        return UNCLOSED_TAG.matcher(template).find() && !RAW_BLOCK.matcher(template).find();
    }

    private static String asText(Object value) {
        return Json.text(Json.MAPPER.valueToTree(value));
    }
}
