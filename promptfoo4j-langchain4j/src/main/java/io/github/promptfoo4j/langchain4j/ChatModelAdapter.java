package io.github.promptfoo4j.langchain4j;

import dev.langchain4j.model.chat.ChatModel;
import io.github.promptfoo4j.core.Provider;
import io.github.promptfoo4j.core.ProviderAdapter;
import io.github.promptfoo4j.core.ProviderSpec;
import java.util.List;
import java.util.function.Supplier;

/**
 * Uses a {@link ChatModel} of the application as a provider.
 *
 * <p>The only options are {@code inputCost} and {@code outputCost}. Any other setting belongs to the model.
 */
public final class ChatModelAdapter implements ProviderAdapter {

    /** Creates the adapter. Usually called by {@link java.util.ServiceLoader}. */
    public ChatModelAdapter() {}

    @Override
    public boolean supports(Class<?> type) {
        return ChatModel.class.isAssignableFrom(type);
    }

    @Override
    public Provider create(Class<?> type, Supplier<?> target, ProviderSpec spec) {
        ProviderOptions options = new ProviderOptions(spec);
        Pricing pricing = Pricing.read(options);
        options.rejectUnread();
        return new ChatModelProvider(() -> (ChatModel) target.get(), pricing, new Secrets(List.of()));
    }
}
