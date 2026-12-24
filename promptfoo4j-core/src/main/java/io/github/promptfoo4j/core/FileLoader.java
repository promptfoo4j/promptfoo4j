package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;
import org.snakeyaml.engine.v2.exceptions.YamlEngineException;
import org.snakeyaml.engine.v2.schema.CoreSchema;

final class FileLoader {

    static final String PREFIX = "file://";

    private final Path baseDir;

    FileLoader(Path baseDir) {
        this.baseDir = baseDir;
    }

    static boolean isReference(String value) {
        return value.startsWith(PREFIX);
    }

    static boolean isPattern(String reference) {
        return reference.matches(".*[*?\\[{].*");
    }

    static String extension(String reference) {
        String name = reference.substring(reference.lastIndexOf('/') + 1);
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    Path resolve(String reference) {
        return baseDir.resolve(reference.substring(PREFIX.length())).normalize();
    }

    String read(String reference, String path) {
        return read(resolve(reference), path);
    }

    JsonNode readTree(String reference, String path) {
        return parseYaml(read(reference, path), path + " (" + reference + ")");
    }

    List<String> expand(String reference, String path) {
        if (!isPattern(reference)) {
            if (!Files.isRegularFile(resolve(reference))) {
                throw ConfigException.at(path, "file not found: " + resolve(reference));
            }
            return List.of(reference);
        }
        String pattern = reference.substring(PREFIX.length()).replaceFirst("^\\./", "");
        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + pattern);
        try (Stream<Path> files = Files.walk(baseDir)) {
            List<String> matches = files.filter(Files::isRegularFile)
                    .map(baseDir::relativize)
                    .filter(matcher::matches)
                    .map(file -> PREFIX + file.toString().replace('\\', '/'))
                    .sorted()
                    .toList();
            if (matches.isEmpty()) {
                throw ConfigException.at(path, "no files match " + reference + " in " + baseDir);
            }
            return matches;
        } catch (IOException e) {
            throw new ConfigException(path + ": cannot list files in " + baseDir, e);
        }
    }

    static String read(Path file, String path) {
        try {
            String text = Files.readString(file);
            return text.startsWith("\uFEFF") ? text.substring(1) : text;
        } catch (IOException e) {
            throw new ConfigException(path + ": cannot read " + file, e);
        }
    }

    // JavaScript has a single number type, so 5.0 and 5 must be indistinguishable after loading.
    private static Object normalizeNumbers(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> copy = new LinkedHashMap<>();
            map.forEach((key, item) -> copy.put(key, normalizeNumbers(item)));
            return copy;
        }
        if (value instanceof List<?> list) {
            List<Object> copy = new ArrayList<>(list.size());
            list.forEach(item -> copy.add(normalizeNumbers(item)));
            return copy;
        }
        if (value instanceof Double number && number == Math.rint(number) && Math.abs(number) < 1L << 53) {
            return number.longValue();
        }
        return value;
    }

    static JsonNode parseYaml(String text, String source) {
        LoadSettings settings = LoadSettings.builder()
                .setLabel(source)
                .setSchema(new CoreSchema())
                .build();
        try {
            return Json.MAPPER.valueToTree(normalizeNumbers(new Load(settings).loadFromString(text)));
        } catch (YamlEngineException e) {
            throw new ConfigException("Invalid YAML in " + source + ": " + e.getMessage(), e);
        }
    }
}
