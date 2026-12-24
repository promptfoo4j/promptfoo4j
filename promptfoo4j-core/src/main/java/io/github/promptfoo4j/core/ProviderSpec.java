package io.github.promptfoo4j.core;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** A provider as declared in the configuration. Immutable. */
public final class ProviderSpec {

    private final String id;
    private final String label;
    private final Map<String, Object> config;
    private final String path;
    private final Map<String, String> env;

    ProviderSpec(String id, String label, Map<String, Object> config, String path) {
        this(id, label, config, path, System.getenv());
    }

    private ProviderSpec(
            String id, String label, Map<String, Object> config, String path, Map<String, String> env) {
        this.id = Objects.requireNonNull(id, "id");
        this.label = label;
        this.config = Immutable.copyOf(Objects.requireNonNull(config, "config"));
        this.path = path;
        this.env = env;
    }

    /** Creates a declaration without a label. */
    public static ProviderSpec of(String id, Map<String, Object> config) {
        return new ProviderSpec(id, null, config, "provider \"" + id + "\"");
    }

    ProviderSpec resolve(Templates templates) {
        try {
            return new ProviderSpec(
                    templates.renderEnv(id),
                    label == null ? null : templates.renderEnv(label),
                    templates.renderEnv(config),
                    path,
                    templates.env());
        } catch (IllegalArgumentException e) {
            throw new ConfigException(path + ": " + e.getMessage(), e);
        }
    }

    /** Provider identifier, such as {@code java:summarizer}. */
    public String id() {
        return id;
    }

    /** Declared label; empty if there is none. */
    public Optional<String> label() {
        return Optional.ofNullable(label);
    }

    /** Provider options as an unmodifiable map; empty if none are declared. */
    public Map<String, Object> config() {
        return config;
    }

    /** Position in the configuration file, such as {@code providers[0]}, to use in error messages. */
    public String path() {
        return path;
    }

    /** Environment variable, taking the {@code env} key of the file into account; empty if it is not set. */
    public Optional<String> env(String name) {
        return Optional.ofNullable(env.get(name));
    }

    /** Name shown in results: the label, or the last segment of the identifier. */
    public String displayName() {
        return label != null ? label : id.substring(id.lastIndexOf(':') + 1);
    }

    /** Describes the provider without the option values, which may contain credentials. */
    @Override
    public String toString() {
        return "ProviderSpec[id=" + id + ", label=" + label + ", config=" + config.keySet() + "]";
    }
}
