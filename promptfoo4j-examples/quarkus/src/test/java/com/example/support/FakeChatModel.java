package com.example.support;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import io.quarkus.arc.profile.IfBuildProfile;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;

/** Stands in for the model, so that the tests run offline. Answers as the assistant or as the judge. */
@ApplicationScoped
@Alternative
@Priority(1)
@IfBuildProfile("test")
public class FakeChatModel implements ChatModel {

    @Override
    public ChatResponse doChat(ChatRequest request) {
        String prompt = ((UserMessage) request.messages().get(request.messages().size() - 1)).singleText();
        String answer = prompt.contains("<Rubric>") ? judge(prompt) : "Hello, Ana! I am sorry about that. We will help.";
        return ChatResponse.builder()
                .aiMessage(AiMessage.from(answer))
                .tokenUsage(new TokenUsage(50, 12))
                .build();
    }

    private static String judge(String prompt) {
        boolean apologizes = prompt.contains("sorry");
        return "{\"pass\": " + apologizes + ", \"reason\": \"looked for an apology\"}";
    }
}
