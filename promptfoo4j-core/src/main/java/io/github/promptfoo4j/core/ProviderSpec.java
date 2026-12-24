package io.github.promptfoo4j.core;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** A provider as declared in the configuration. Immutable. */
public final class ProviderSpec {

    private final String id;
    private final String label;
    private final Map<String, Object> config;

    ProviderSpec(String id, String label, Map<String, Object> config) {
        this.id = Objects.requireNonNull(id, "id");
        this.label = label;
        this.config = Immutable.copyOf(Objects.requireNonNull(config, "config"));
    }

    /** Creates a declaration without a label. */
    public static ProviderSpec of(String id, Map<String, Object> config) {
        return new ProviderSpec(id, null, config);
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
