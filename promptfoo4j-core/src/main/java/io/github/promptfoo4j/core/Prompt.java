package io.github.promptfoo4j.core;

/**
 * A prompt template.
 *
 * @param id    identifier declared in the configuration, or {@code null}
 * @param label name shown in results
 * @param raw   template text, before variables are rendered
 */
public record Prompt(String id, String label, String raw) {}
