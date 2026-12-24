package io.github.promptfoo4j.examples.support;

import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;

class SupportReplyTest {

    record Ticket(String customer, String problem) {}

    record Grading(String output, String rubric) {}

    private final SupportAssistant assistant = new SupportAssistant();

    @PromptfooProvider("support")
    String reply(Ticket ticket) {
        return assistant.reply(ticket.customer(), ticket.problem());
    }

    /** Stands in for a model. It receives the output and the rubric, and answers with a verdict in JSON. */
    @PromptfooProvider("judge")
    String judge(Grading grading) {
        boolean apologizes = grading.output().contains("sorry");
        return """
                {"pass": %s, "score": %s, "reason": "looked for an apology"}
                """.formatted(apologizes, apologizes ? 1 : 0);
    }

    @PromptfooTest("support/promptfooconfig.yaml")
    void repliesPolitely() {}
}
