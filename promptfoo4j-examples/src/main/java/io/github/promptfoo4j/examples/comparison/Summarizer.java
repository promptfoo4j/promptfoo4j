package io.github.promptfoo4j.examples.comparison;

import java.util.Arrays;

/** Shortens a text. */
public interface Summarizer {

    String summarize(String text);

    /** Keeps only the first sentence. */
    static Summarizer firstSentence() {
        return text -> text.substring(0, text.indexOf('.') + 1);
    }

    /** Keeps the first words, up to a limit. */
    static Summarizer firstWords(int limit) {
        return text -> {
            String[] words = text.split("\\s+");
            return String.join(" ", Arrays.copyOf(words, Math.min(limit, words.length)));
        };
    }
}
