package io.github.promptfoo4j.langchain4j;

import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.request.ResponseFormatType;
import dev.langchain4j.model.chat.request.json.JsonRawSchema;
import dev.langchain4j.model.chat.request.json.JsonSchema;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.ollama.OllamaChatRequestParameters;
import io.github.promptfoo4j.core.ProviderSpec;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

final class OllamaModels {

    private static final String SUPPORTED_IDS = "ollama:chat:<model> or ollama:<model>";
    private static final Set<String> CHAT_TYPES = Set.of("chat", "completion");
    private static final Set<String> OTHER_TYPES = Set.of("embedding", "embeddings");

    private OllamaModels() {}

    static ModelSetup configure(ProviderSpec spec, ProviderOptions options) {
        ModelId id = ModelId.parse(spec);
        if (OTHER_TYPES.contains(id.type())) {
            throw ModelId.unsupported(spec, SUPPORTED_IDS);
        }
        String model = ModelId.requireModel(spec, CHAT_TYPES.contains(id.type()) ? id.rest() : id.whole());
        String key = spec.env("OLLAMA_API_KEY").filter(value -> !value.isBlank()).orElse(null);
        options.rejectShowThinking();

        OllamaChatModel.OllamaChatModelBuilder builder = OllamaChatModel.builder()
                .modelName(model)
                .baseUrl(spec.env("OLLAMA_BASE_URL")
                        .filter(url -> !url.isBlank())
                        .orElse("http://localhost:11434"))
                .customHeaders(key == null ? Map.of() : Map.of("Authorization", "Bearer " + key))
                .timeout(options.timeout())
                .maxRetries(options.integer("maxRetries"))
                .temperature(options.number("temperature"))
                .topK(options.integer("top_k"))
                .topP(options.number("top_p"))
                .minP(options.number("min_p"))
                .seed(options.integer("seed"))
                .numPredict(options.integer("num_predict"))
                .numCtx(options.integer("num_ctx"))
                .repeatLastN(options.integer("repeat_last_n"))
                .repeatPenalty(options.number("repeat_penalty"))
                .stop(options.texts("stop"))
                .think(options.flag("think"))
                .responseFormat(format(options))
                .defaultRequestParameters(OllamaChatRequestParameters.builder()
                        .typicalP(options.number("typical_p"))
                        .numKeep(options.integer("num_keep"))
                        .numBatch(options.integer("num_batch"))
                        .numGPU(options.integer("num_gpu"))
                        .mainGPU(options.integer("main_gpu"))
                        .numThread(options.integer("num_thread"))
                        .useMmap(options.flag("use_mmap"))
                        .keepAlive(options.integer("keep_alive"))
                        .build());
        return new ModelSetup(builder::build, new Secrets(Collections.singletonList(key)));
    }

    private static ResponseFormat format(ProviderOptions options) {
        if (options.isObject("format")) {
            return ResponseFormat.builder()
                    .type(ResponseFormatType.JSON)
                    .jsonSchema(JsonSchema.builder()
                            .name("output")
                            .rootElement(JsonRawSchema.from(JsonText.write(options.map("format"))))
                            .build())
                    .build();
        }
        String format = options.text("format");
        if (format == null) {
            return null;
        }
        if (!format.equals("json")) {
            throw options.invalid("format", "\"json\" or a JSON schema");
        }
        return ResponseFormat.JSON;
    }
}
