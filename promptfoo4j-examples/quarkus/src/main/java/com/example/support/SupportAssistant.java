package com.example.support;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import jakarta.enterprise.context.ApplicationScoped;

/** Writes the first reply to a customer. */
@ApplicationScoped
public class SupportAssistant {

    private static final SystemMessage INSTRUCTIONS = SystemMessage.from("""
            You answer customers of an online store. Greet the customer by name, apologize for the problem,
            and say what happens next. Use at most three sentences.""");

    private final ChatModel model;

    public SupportAssistant(ChatModel model) {
        this.model = model;
    }

    public String reply(String customer, String problem) {
        UserMessage message = UserMessage.from("Customer: " + customer + "\nProblem: " + problem);
        return model.chat(INSTRUCTIONS, message).aiMessage().text();
    }
}
