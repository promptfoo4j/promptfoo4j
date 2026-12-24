package io.github.promptfoo4j.examples.support;

/** Answers customers. A real application would call a model here. */
public class SupportAssistant {

    public String reply(String customer, String problem) {
        String apology = problem.contains("late") || problem.contains("broken") ? "I am sorry about that. " : "";
        return "Hello, " + customer + ". " + apology + "I am checking your order and will write again today.";
    }
}
