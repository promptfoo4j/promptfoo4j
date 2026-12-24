package io.github.promptfoo4j.core;

import java.util.Map;

/**
 * A provider as declared in the configuration.
 *
 * @param id     provider identifier, such as {@code java:summarizer}
 * @param label  declared label, or {@code null}
 * @param config provider options; empty when none are declared
 */
public record ProviderSpec(String id, String label, Map<String, Object> config) {

    /** Name shown in results: the label, or the last segment of the identifier. */
    public String displayName() {
        return label != null ? label : id.substring(id.lastIndexOf(':') + 1);
    }
}
