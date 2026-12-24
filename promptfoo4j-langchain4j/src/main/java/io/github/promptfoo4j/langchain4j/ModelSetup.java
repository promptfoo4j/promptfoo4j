package io.github.promptfoo4j.langchain4j;

import dev.langchain4j.model.chat.ChatModel;
import java.util.function.Supplier;

record ModelSetup(Supplier<ChatModel> builder, Secrets secrets) {}
