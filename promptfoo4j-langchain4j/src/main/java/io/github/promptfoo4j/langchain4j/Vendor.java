package io.github.promptfoo4j.langchain4j;

import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.ProviderSpec;
import java.util.Arrays;
import java.util.Optional;

enum Vendor {
    OPENAI("openai:", "langchain4j-open-ai", "dev.langchain4j.model.openai.OpenAiChatModel") {
        @Override
        ModelSetup configure(ProviderSpec spec, ProviderOptions options) {
            return OpenAiModels.configure(spec, options);
        }
    },
    ANTHROPIC("anthropic:", "langchain4j-anthropic", "dev.langchain4j.model.anthropic.AnthropicChatModel") {
        @Override
        ModelSetup configure(ProviderSpec spec, ProviderOptions options) {
            return AnthropicModels.configure(spec, options);
        }
    },
    OLLAMA("ollama:", "langchain4j-ollama", "dev.langchain4j.model.ollama.OllamaChatModel") {
        @Override
        ModelSetup configure(ProviderSpec spec, ProviderOptions options) {
            return OllamaModels.configure(spec, options);
        }
    };

    private final String prefix;
    private final String artifact;
    private final String modelClass;

    Vendor(String prefix, String artifact, String modelClass) {
        this.prefix = prefix;
        this.artifact = artifact;
        this.modelClass = modelClass;
    }

    static Optional<Vendor> find(String id) {
        return Arrays.stream(values()).filter(vendor -> id.startsWith(vendor.prefix)).findFirst();
    }

    abstract ModelSetup configure(ProviderSpec spec, ProviderOptions options);

    void requireDependency(ProviderSpec spec) {
        try {
            Class.forName(modelClass, false, Vendor.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw ConfigException.at(
                    spec.path(), "\"" + spec.id() + "\" requires the dependency dev.langchain4j:" + artifact);
        }
    }
}
