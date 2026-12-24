package com.example.support;

import dev.langchain4j.model.chat.ChatModel;
import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
class SupportTest {

    record Ticket(String customer, String problem) {}

    @Inject
    SupportAssistant assistant;

    @Inject
    @PromptfooProvider("model")
    ChatModel model;

    @PromptfooProvider("assistant")
    String reply(Ticket ticket) {
        return assistant.reply(ticket.customer(), ticket.problem());
    }

    /** Tests the code of the application. The model of the application is also the judge. */
    @PromptfooTest("assistant.yaml")
    void repliesPolitely() {}

    /** Compares versions of a prompt, sent directly to the model of the application. */
    @PromptfooTest("prompts.yaml")
    void comparesPrompts() {}
}
