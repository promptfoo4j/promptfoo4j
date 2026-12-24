package io.github.promptfoo4j.core;

import java.util.Optional;

enum AssertionType {
    ASSERT_SET("assert-set"),
    CONTAINS("contains"),
    CONTAINS_ALL("contains-all"),
    CONTAINS_ANY("contains-any"),
    COST("cost"),
    EQUALS("equals"),
    ICONTAINS("icontains"),
    ICONTAINS_ALL("icontains-all"),
    ICONTAINS_ANY("icontains-any"),
    LATENCY("latency"),
    LEVENSHTEIN("levenshtein"),
    LLM_RUBRIC("llm-rubric"),
    REGEX("regex"),
    STARTS_WITH("starts-with"),
    WORD_COUNT("word-count");

    private final String id;

    AssertionType(String id) {
        this.id = id;
    }

    String id() {
        return id;
    }

    boolean needsValue() {
        return this != ASSERT_SET && this != COST && this != LATENCY && this != LLM_RUBRIC;
    }

    static Optional<AssertionType> find(String id) {
        for (AssertionType type : values()) {
            if (type.id.equals(id)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
