package io.github.promptfoo4j.langchain4j;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.FinishReason;
import dev.langchain4j.model.output.TokenUsage;
import io.github.promptfoo4j.core.ProviderRequest;
import io.github.promptfoo4j.core.ProviderResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ChatModelProviderTest {

    private final List<ChatRequest> requests = new ArrayList<>();
    private TokenUsage usage = new TokenUsage(10, 5);
    private String text = "answer";
    private final ChatModel model = new ChatModel() {
        @Override
        public ChatResponse doChat(ChatRequest request) {
            requests.add(request);
            return ChatResponse.builder()
                    .aiMessage(AiMessage.from(text == null ? "" : text))
                    .tokenUsage(usage)
                    .finishReason(FinishReason.LENGTH)
                    .build();
        }
    };

    @ParameterizedTest
    @ValueSource(strings = {
            "Say \"hi\"", "{\"role\": \"user\", \"content\": \"x\"}", "[1, 2]", "[INST] hi [/INST]", "[]", "\"text\"",
            "[{\"name\": \"x\"}]", "- item"
    })
    void otherPromptsBecomeOneUserMessage(String prompt) throws Exception {
        assertThat(send(prompt)).containsExactly(UserMessage.from(prompt));
    }

    @Test
    void jsonConversationsBecomeMessages() throws Exception {
        assertThat(send("""
                [{"role": "system", "content": "s"}, {"role": "developer", "content": "d"},
                 {"role": "user", "content": "u"}, {"role": "assistant", "content": "a"},
                 {"role": "user", "content": [{"type": "text", "text": "1"}, {"type": "text", "text": "2"}]}]"""))
                .containsExactly(
                        SystemMessage.from("s"),
                        SystemMessage.from("d"),
                        UserMessage.from("u"),
                        AiMessage.from("a"),
                        UserMessage.from(TextContent.from("1"), TextContent.from("2")));
    }

    @Test
    void yamlConversationsBecomeMessages() throws Exception {
        assertThat(send("- role: system\n  content: s\n- role: user\n  content: u\n"))
                .containsExactly(SystemMessage.from("s"), UserMessage.from("u"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            [{"role": "tool", "content": "x"}]                                          | [0].role: "tool" is not supported
            [{"role": "user", "content": "x"}, {"content": "y"}]                        | [1].role
            [{"role": "user"}]                                                          | [0].content
            [{"role": "user", "content": "x", "name": "n"}]                             | [0].name: "name" is not supported
            [{"role": "user", "content": [{"type": "image_url", "image_url": {}}]}]     | [0].content[0].type: "image_url" is not supported
            [{"role": "user", "content": "say "hi""}]                                   | not valid JSON
            - role: [                                                                   | not valid YAML
            """)
    void rejectsConversationsThatCannotBeConverted(String prompt, String message) {
        assertThatThrownBy(() -> send(prompt)).hasMessageContaining(message);
        assertThat(requests).isEmpty();
    }

    @Test
    void reportsTokensAndCost() throws Exception {
        ProviderResponse response = provider(new Pricing(0.1, 2.0)).call(ProviderRequest.of("hi", Map.of()));

        assertThat(response.output()).isEqualTo("answer");
        assertThat(response.inputTokens()).hasValue(10);
        assertThat(response.outputTokens()).hasValue(5);
        assertThat(response.cost()).hasValue(11.0);
    }

    @Test
    void theCostIsUnknownWithoutPricesOrTokens() throws Exception {
        assertThat(provider(null).call(ProviderRequest.of("hi", Map.of())).cost()).isEmpty();
        usage = null;
        ProviderResponse response = provider(new Pricing(0.1, 2.0)).call(ProviderRequest.of("hi", Map.of()));
        assertThat(response.cost()).isEmpty();
        assertThat(response.inputTokens()).isEmpty();
    }

    @Test
    void anAnswerWithoutTextIsAnError() {
        text = null;

        assertThatThrownBy(() -> send("hi")).hasMessageContaining("no text").hasMessageContaining("LENGTH");
    }

    private List<ChatMessage> send(String prompt) throws Exception {
        provider(null).call(ProviderRequest.of(prompt, Map.of()));
        return requests.get(0).messages();
    }

    private ChatModelProvider provider(Pricing pricing) {
        return new ChatModelProvider(() -> model, pricing, new Secrets(List.of()));
    }
}
