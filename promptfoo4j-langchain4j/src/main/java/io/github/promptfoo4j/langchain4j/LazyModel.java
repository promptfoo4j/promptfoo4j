package io.github.promptfoo4j.langchain4j;

import dev.langchain4j.model.chat.ChatModel;
import java.util.function.Supplier;

// Tests are listed without calling any model, so a missing key must only fail in the first call.
final class LazyModel implements Supplier<ChatModel> {

    private final ModelSetup setup;
    private ChatModel model;

    LazyModel(ModelSetup setup) {
        this.setup = setup;
    }

    @Override
    public synchronized ChatModel get() {
        if (model == null) {
            model = setup.builder().get();
        }
        return model;
    }
}
