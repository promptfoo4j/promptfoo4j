package io.github.promptfoo4j.core;

import java.util.Objects;
import java.util.Optional;

/** A prompt template. Immutable. */
public final class Prompt {

    private final String id;
    private final String label;
    private final String raw;

    Prompt(String id, String label, String raw) {
        this.id = id;
        this.label = Objects.requireNonNull(label, "label");
        this.raw = Objects.requireNonNull(raw, "raw");
    }

    /** Identifier declared in the configuration; empty if there is none. */
    public Optional<String> id() {
        return Optional.ofNullable(id);
    }

    /** Name shown in results: the declared label, or the file or text of the prompt. */
    public String label() {
        return label;
    }

    /** Template text, before variables are rendered. */
    public String raw() {
        return raw;
    }

    @Override
    public String toString() {
        return label;
    }
}
