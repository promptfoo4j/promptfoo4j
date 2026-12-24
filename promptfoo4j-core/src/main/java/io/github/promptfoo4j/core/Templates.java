package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class Templates {

    private static final Pattern REFERENCE = Pattern.compile("\\{\\{\\s*(\\w+)\\s*}}");
    private static final Pattern REFERENCE_ROOT = Pattern.compile("\\{\\{\\s*([A-Za-z_]\\w*)");
    private static final Pattern UNCLOSED_TAG =
            Pattern.compile("\\{%[^%]*$|\\{\\{[^}]*$|\\{#[^#]*$", Pattern.MULTILINE);
    private static final Pattern RAW_BLOCK =
            Pattern.compile("\\{%\\s*raw\\s*%}.*\\{%\\s*endraw\\s*%}", Pattern.DOTALL);
    private static final Pattern ENV_TEMPLATE =
            Pattern.compile("\\{\\{\\s*env(?:\\.(\\w+)|\\[['\"]([^'\"]+)['\"]])(?:(?!}}).)*}}", Pattern.DOTALL);
    private static final int MAX_REFERENCE_PASSES = 5;

    private final TemplateEngine engine = findEngine();
    private final Map<String, String> env;

    Templates(Map<String, String> envOverrides) {
        env = new HashMap<>(System.getenv());
        env.putAll(envOverrides);
    }

    private static TemplateEngine findEngine() {
        List<TemplateEngine> engines = new ArrayList<>();
        ServiceLoader.load(TemplateEngine.class).forEach(engines::add);
        if (engines.size() > 1) {
            throw new ConfigException("more than one template engine in the class path: "
                    + engines.stream().map(engine -> engine.getClass().getName()).collect(Collectors.joining(", ")));
        }
        return engines.isEmpty() ? new JinjavaEngine() : engines.get(0);
    }

    String render(String template, Map<String, Object> vars) {
        if (hasUnclosedTag(template)) {
            return template;
        }
        Map<String, Object> scope = new HashMap<>(vars);
        scope.put("env", env);
        try {
            return engine.render(template, scope);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Cannot render template: " + e.getMessage(), e);
        }
    }

    Map<String, String> env() {
        return Collections.unmodifiableMap(env);
    }

    // As in promptfoo, a template whose variable is not set stays as it is.
    String renderEnv(String text) {
        return ENV_TEMPLATE.matcher(text).replaceAll(match -> {
            String name = match.group(1) != null ? match.group(1) : match.group(2);
            boolean canRender = env.containsKey(name) || match.group().contains("|");
            return Matcher.quoteReplacement(canRender ? render(match.group(), Map.of()) : match.group());
        });
    }

    Map<String, Object> renderEnv(Map<String, Object> values) {
        Map<String, Object> rendered = new LinkedHashMap<>();
        values.forEach((key, value) -> rendered.put(key, renderEnvIn(value)));
        return rendered;
    }

    private Object renderEnvIn(Object value) {
        if (value instanceof String text) {
            return renderEnv(text);
        }
        if (value instanceof List<?> list) {
            return list.stream().map(this::renderEnvIn).collect(Collectors.toCollection(ArrayList::new));
        }
        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> rendered = new LinkedHashMap<>();
            map.forEach((key, item) -> rendered.put(key, renderEnvIn(item)));
            return rendered;
        }
        return value;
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

    String renderRubricPrompt(String raw, Map<String, Object> vars) {
        return Json.parse(raw)
                .map(json -> Json.stringify(render(json, vars), ""))
                .orElseGet(() -> render(raw, vars));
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
