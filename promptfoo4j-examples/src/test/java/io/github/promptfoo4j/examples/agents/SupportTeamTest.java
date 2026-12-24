package io.github.promptfoo4j.examples.agents;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;

class SupportTeamTest {

    @PromptfooProvider("team")
    private final SupportTeam team = SupportTeam.create(new FakeModel());

    @PromptfooTest("agents/promptfooconfig.yaml")
    void answersTickets() {}

    /** Stands in for a model, so that the example runs offline. */
    private static final class FakeModel implements ChatModel {

        @Override
        public ChatResponse doChat(ChatRequest request) {
            String prompt = ((UserMessage) request.messages().get(0)).singleText();
            return ChatResponse.builder()
                    .aiMessage(AiMessage.from(answer(prompt)))
                    .tokenUsage(new TokenUsage(40, 10))
                    .build();
        }

        private static String answer(String prompt) {
            if (prompt.startsWith("Answer with one word")) {
                return prompt.contains("charged") ? "billing" : "delivery";
            }
            return prompt.contains("the billing team")
                    ? "The billing team will return your money."
                    : "The delivery team is looking for your order.";
        }
    }
}
