package io.github.promptfoo4j.langchain4j.agentic;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

final class FakeModel implements ChatModel {

    final List<List<ChatMessage>> requests = new CopyOnWriteArrayList<>();
    private final String name;
    private final TokenUsage usage;
    private final Function<String, String> answer;

    FakeModel(String name, TokenUsage usage, Function<String, String> answer) {
        this.name = name;
        this.usage = usage;
        this.answer = answer;
    }

    static FakeModel echo() {
        return new FakeModel("fake", new TokenUsage(10, 5), prompt -> "<" + prompt + ">");
    }

    @Override
    public ChatResponse doChat(ChatRequest request) {
        requests.add(List.copyOf(request.messages()));
        String prompt = request.messages().stream()
                .filter(UserMessage.class::isInstance)
                .map(message -> ((UserMessage) message).singleText())
                .reduce((first, last) -> last)
                .orElseThrow();
        return ChatResponse.builder()
                .aiMessage(AiMessage.from(answer.apply(prompt)))
                .modelName(name)
                .tokenUsage(usage)
                .build();
    }
}
