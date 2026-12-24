package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.schema.Error;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.stream.Collectors;

final class ConfigSchema {

    private static final int MAX_REPORTED_ERRORS = 5;
    private static final JsonNode SOURCE = load();
    private static final Schema SCHEMA =
            SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_7).getSchema(SOURCE);

    private ConfigSchema() {}

    static JsonNode source() {
        return SOURCE;
    }

    static void validate(JsonNode config, String file) {
        List<Error> errors = SCHEMA.validate(config);
        if (errors.isEmpty()) {
            return;
        }
        // Every branch of a failed union reports errors; the deepest ones point at the actual mistake.
        int depth = errors.stream().mapToInt(ConfigSchema::depth).max().orElse(0);
        String details = errors.stream()
                .filter(error -> depth(error) == depth)
                .map(error -> "\n  " + path(error) + ": " + error.getMessage())
                .distinct()
                .limit(MAX_REPORTED_ERRORS)
                .collect(Collectors.joining());
        throw new ConfigException(file + " does not match the promptfoo schema:" + details);
    }

    private static int depth(Error error) {
        return error.getInstanceLocation().getNameCount();
    }

    private static String path(Error error) {
        StringBuilder path = new StringBuilder();
        for (int i = 0; i < error.getInstanceLocation().getNameCount(); i++) {
            Object element = error.getInstanceLocation().getElement(i);
            if (element instanceof Integer index) {
                path.append('[').append(index).append(']');
            } else {
                path.append(path.isEmpty() ? "" : ".").append(element);
            }
        }
        return path.isEmpty() ? "(root)" : path.toString();
    }

    private static JsonNode load() {
        try (InputStream in = ConfigSchema.class.getResourceAsStream("config-schema.json")) {
            return Json.MAPPER.readTree(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
