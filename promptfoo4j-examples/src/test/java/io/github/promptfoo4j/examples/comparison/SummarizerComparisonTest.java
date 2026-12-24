package io.github.promptfoo4j.examples.comparison;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.promptfoo4j.core.EvalResult;
import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;

class SummarizerComparisonTest {

    @PromptfooProvider("first-sentence")
    String firstSentence(String prompt) {
        return Summarizer.firstSentence().summarize(prompt);
    }

    @PromptfooProvider("first-words")
    String firstWords(String prompt) {
        return Summarizer.firstWords(8).summarize(prompt);
    }

    @PromptfooTest("comparison/promptfooconfig.yaml")
    void summarizes(EvalResult result) {
        result.assertPassed();
        assertTrue(result.output().length() < result.prompt().length(), "the summary should be shorter");
    }
}
