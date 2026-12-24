package io.github.promptfoo4j.langchain4j;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.Provider;
import io.github.promptfoo4j.core.ProviderAdapter;
import io.github.promptfoo4j.core.ProviderRequest;
import io.github.promptfoo4j.core.ProviderResponse;
import io.github.promptfoo4j.core.ProviderSpec;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ChatModelAdapterTest {

    private final ProviderAdapter adapter =
            ServiceLoader.load(ProviderAdapter.class).findFirst().orElseThrow();

    @Test
    void supportsChatModelsAndTheirImplementations() {
        assertThat(adapter.supports(ChatModel.class)).isTrue();
        assertThat(adapter.supports(FixedModel.class)).isTrue();
        assertThat(adapter.supports(Object.class)).isFalse();
    }

    @Test
    void readsTheModelInEachCall() throws Exception {
        AtomicInteger reads = new AtomicInteger();
        Provider provider = adapter.create(
                ChatModel.class, () -> new FixedModel("answer " + reads.incrementAndGet()), spec(Map.of()));

        assertThat(reads).hasValue(0);
        assertThat(call(provider).output()).isEqualTo("answer 1");
        assertThat(call(provider).output()).isEqualTo("answer 2");
    }

    @Test
    void calculatesTheCostFromTheDeclaredPrices() throws Exception {
        Provider provider = adapter.create(
                ChatModel.class, () -> new FixedModel("a"), spec(Map.of("inputCost", 0.1, "outputCost", 2)));

        ProviderResponse response = call(provider);

        assertThat(response.inputTokens()).hasValue(10);
        assertThat(response.outputTokens()).hasValue(5);
        assertThat(response.cost()).hasValue(11.0);
    }

    @Test
    void rejectsOptionsThatBelongToTheModel() {
        assertThatThrownBy(() -> adapter.create(ChatModel.class, () -> null, spec(Map.of("temperature", 0))))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("config.temperature")
                .hasMessageContaining("not supported");
    }

    private static ProviderSpec spec(Map<String, Object> config) {
        return ProviderSpec.of("java:model", config);
    }

    private static ProviderResponse call(Provider provider) throws Exception {
        return provider.call(ProviderRequest.of("hi", Map.of()));
    }

    private record FixedModel(String answer) implements ChatModel {

        @Override
        public ChatResponse doChat(ChatRequest request) {
            return ChatResponse.builder()
                    .aiMessage(AiMessage.from(answer))
                    .tokenUsage(new TokenUsage(10, 5))
                    .build();
        }
    }
}
