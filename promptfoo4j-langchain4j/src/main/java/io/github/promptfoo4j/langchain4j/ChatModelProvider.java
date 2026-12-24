package io.github.promptfoo4j.langchain4j;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import io.github.promptfoo4j.core.Provider;
import io.github.promptfoo4j.core.ProviderRequest;
import io.github.promptfoo4j.core.ProviderResponse;
import java.util.List;
import java.util.function.Supplier;

final class ChatModelProvider implements Provider {

    private final Supplier<ChatModel> model;
    private final Pricing pricing;
    private final Secrets secrets;

    ChatModelProvider(Supplier<ChatModel> model, Pricing pricing, Secrets secrets) {
        this.model = model;
        this.pricing = pricing;
        this.secrets = secrets;
    }

    @Override
    public ProviderResponse call(ProviderRequest request) {
        List<ChatMessage> messages = ChatPrompt.parse(request.prompt());
        try {
            return toResponse(model.get().chat(ChatRequest.builder().messages(messages).build()));
        } catch (RuntimeException e) {
            throw secrets.clean(e);
        }
    }

    private ProviderResponse toResponse(ChatResponse response) {
        String text = response.aiMessage().text();
        if (text == null || text.isEmpty()) {
            throw new IllegalStateException(
                    "the model returned no text; it stopped with the reason " + response.finishReason());
        }
        ProviderResponse.Builder builder = ProviderResponse.builder(text);
        TokenUsage usage = response.tokenUsage();
        if (usage != null && usage.inputTokenCount() != null) {
            builder.inputTokens(usage.inputTokenCount());
        }
        if (usage != null && usage.outputTokenCount() != null) {
            builder.outputTokens(usage.outputTokenCount());
        }
        if (pricing != null) {
            pricing.costOf(usage).ifPresent(builder::cost);
        }
        return builder.build();
    }
}
