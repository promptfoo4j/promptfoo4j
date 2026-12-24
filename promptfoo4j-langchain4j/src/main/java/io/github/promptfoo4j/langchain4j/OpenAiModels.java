package io.github.promptfoo4j.langchain4j;

import dev.langchain4j.http.client.HttpClientBuilderLoader;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.request.ResponseFormatType;
import dev.langchain4j.model.chat.request.json.JsonRawSchema;
import dev.langchain4j.model.chat.request.json.JsonSchema;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiResponsesChatModel;
import io.github.promptfoo4j.core.ProviderSpec;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;

final class OpenAiModels {

    private static final String SUPPORTED_IDS =
            "openai:chat:<model>, openai:responses:<model> or openai:<model>, with a text model";
    private static final Pattern NOT_TEXT_MODEL = Pattern.compile(
            "embedding|moderation|realtime|transcri|whisper|tts|dall-e|gpt-image|chatgpt-image|sora|instruct|audio");
    private static final Set<String> OTHER_TYPES = Set.of(
            "completion", "embedding", "embeddings", "moderation", "realtime", "decisions", "transcription", "tts",
            "speech", "live", "image", "video", "agents", "agents-api", "assistant", "chatkit", "codex", "codex-sdk");
    private static final Pattern REASONING_MODEL = Pattern.compile("^(?:.*/)?(?:ft:)?(?:o\\d|gpt-(?:[5-9]|\\d\\d)).*");
    private static final double DEFAULT_TEMPERATURE = 0;
    private static final int DEFAULT_MAX_TOKENS = 1024;
    private static final Set<String> OWN_FIELDS = Set.of(
            "model", "messages", "stream", "stream_options", "n", "temperature", "top_p", "stop", "max_tokens",
            "max_completion_tokens", "presence_penalty", "frequency_penalty", "seed", "user", "response_format",
            "parallel_tool_calls", "store", "metadata", "service_tier", "prompt_cache_key", "reasoning_effort",
            "verbosity", "tools", "tool_choice", "functions", "function_call");

    private OpenAiModels() {}

    static ModelSetup configure(ProviderSpec spec, ProviderOptions options) {
        ModelId id = ModelId.parse(spec);
        boolean responses = id.type().equals("responses");
        String model;
        if (responses || id.type().equals("chat")) {
            model = id.rest().isEmpty() ? options.text("model") : id.rest();
        } else {
            boolean hasType = !id.rest().isEmpty() && !id.type().equals("ft");
            if (hasType || OTHER_TYPES.contains(id.type()) || NOT_TEXT_MODEL.matcher(id.whole()).find()) {
                throw ModelId.unsupported(spec, SUPPORTED_IDS);
            }
            model = id.whole();
        }
        ModelId.requireModel(spec, model);

        ApiKey key = options.apiKey("OPENAI_API_KEY");
        boolean keyRequired = !Boolean.FALSE.equals(options.flag("apiKeyRequired"));
        Map<String, String> headers = options.textMap("headers");
        Connection connection = new Connection(
                model,
                baseUrl(options),
                options.text("organization", "OPENAI_ORGANIZATION"),
                headers,
                options.timeout(),
                () -> keyRequired ? key.require() : key.orNull());
        options.rejectShowThinking();

        List<String> secrets = new ArrayList<>(headers.values());
        secrets.add(key.orNull());
        return new ModelSetup(responses ? responses(connection, options) : chat(connection, options),
                new Secrets(secrets));
    }

    private static Supplier<ChatModel> chat(Connection connection, ProviderOptions options) {
        boolean reasoning = isReasoning(connection.model());
        Integer maxCompletionTokens = reasoning
                ? options.integer("max_completion_tokens", "OPENAI_MAX_COMPLETION_TOKENS")
                : options.integer("max_completion_tokens");
        Integer maxTokens = reasoning || maxCompletionTokens != null
                ? options.integer("max_tokens")
                : withDefault(options.integer("max_tokens", "OPENAI_MAX_TOKENS"), DEFAULT_MAX_TOKENS);

        Map<String, Object> extraFields = new LinkedHashMap<>(options.extraFields("passthrough", OWN_FIELDS));
        String verbosity = options.text("verbosity");
        if (verbosity != null) {
            extraFields.put("verbosity", verbosity);
        }
        Map<String, String> metadata = options.textMap("metadata");
        StructuredOutput output = StructuredOutput.read(options.child("response_format"));

        OpenAiChatModel.OpenAiChatModelBuilder builder = OpenAiChatModel.builder()
                .modelName(connection.model())
                .baseUrl(connection.baseUrl())
                .organizationId(connection.organization())
                .customHeaders(connection.headers())
                .timeout(connection.timeout())
                .maxRetries(options.integer("maxRetries"))
                .temperature(temperature(options, reasoning))
                .topP(options.number("top_p", "OPENAI_TOP_P"))
                .maxTokens(maxTokens)
                .maxCompletionTokens(maxCompletionTokens)
                .presencePenalty(options.number("presence_penalty", "OPENAI_PRESENCE_PENALTY"))
                .frequencyPenalty(options.number("frequency_penalty", "OPENAI_FREQUENCY_PENALTY"))
                .stop(options.texts("stop"))
                .seed(options.integer("seed"))
                .user(options.text("user"))
                .store(options.flag("store"))
                .parallelToolCalls(options.flag("parallel_tool_calls"))
                .promptCacheKey(options.text("prompt_cache_key"))
                .serviceTier(options.text("service_tier"))
                .reasoningEffort(reasoningEffort(options))
                .responseFormat(output.format())
                .strictJsonSchema(output.strict());
        if (!metadata.isEmpty()) {
            builder.metadata(metadata);
        }
        if (!extraFields.isEmpty()) {
            builder.customParameters(extraFields);
        }
        return () -> builder.apiKey(connection.key().get()).build();
    }

    private static Supplier<ChatModel> responses(Connection connection, ProviderOptions options) {
        boolean reasoning = isReasoning(connection.model());
        Integer maxOutputTokens = reasoning
                ? options.integer("max_output_tokens", "OPENAI_MAX_COMPLETION_TOKENS")
                : withDefault(options.integer("max_output_tokens", "OPENAI_MAX_TOKENS"), DEFAULT_MAX_TOKENS);
        StructuredOutput output = StructuredOutput.read(options.child("response_format"));

        OpenAiResponsesChatModel.Builder builder = OpenAiResponsesChatModel.builder()
                .modelName(connection.model())
                .baseUrl(connection.baseUrl())
                .organizationId(connection.organization())
                .customHeaders(connection.headers())
                .temperature(temperature(options, reasoning))
                .topP(options.number("top_p", "OPENAI_TOP_P"))
                .maxOutputTokens(maxOutputTokens)
                .store(options.flag("store"))
                .parallelToolCalls(options.flag("parallel_tool_calls"))
                .promptCacheKey(options.text("prompt_cache_key"))
                .safetyIdentifier(options.text("safety_identifier"))
                .serviceTier(options.text("service_tier"))
                .textVerbosity(options.text("verbosity"))
                .reasoningEffort(reasoningEffort(options))
                .responseFormat(output.format())
                .strictJsonSchema(output.strict());
        return () -> builder.httpClientBuilder(HttpClientBuilderLoader.loadHttpClientBuilder()
                .connectTimeout(connection.timeout())
                .readTimeout(connection.timeout()))
                .apiKey(connection.key().get())
                .build();
    }

    private static String baseUrl(ProviderOptions options) {
        String host = options.text("apiHost", "OPENAI_API_HOST");
        String url = options.text("apiBaseUrl", "OPENAI_API_BASE_URL", "OPENAI_BASE_URL");
        if (host != null) {
            return "https://" + host + "/v1";
        }
        return url != null ? url : "https://api.openai.com/v1";
    }

    private static boolean isReasoning(String model) {
        return REASONING_MODEL.matcher(model).matches();
    }

    private static Double temperature(ProviderOptions options, boolean reasoning) {
        return reasoning
                ? options.number("temperature")
                : withDefault(options.number("temperature", "OPENAI_TEMPERATURE"), DEFAULT_TEMPERATURE);
    }

    private static String reasoningEffort(ProviderOptions options) {
        String nested = options.child("reasoning").text("effort");
        String effort = options.text("reasoning_effort");
        return effort != null ? effort : nested;
    }

    private static <T> T withDefault(T value, T defaultValue) {
        return value != null ? value : defaultValue;
    }

    private record Connection(
            String model,
            String baseUrl,
            String organization,
            Map<String, String> headers,
            Duration timeout,
            Supplier<String> key) {}

    private record StructuredOutput(ResponseFormat format, Boolean strict) {

        static StructuredOutput read(ProviderOptions options) {
            String type = options.text("type");
            if (type == null || type.equals("text")) {
                return new StructuredOutput(null, null);
            }
            if (type.equals("json_object")) {
                return new StructuredOutput(ResponseFormat.JSON, null);
            }
            if (!type.equals("json_schema")) {
                throw options.unsupported("type", type);
            }
            ProviderOptions schema = options.child("json_schema");
            String name = schema.text("name");
            if (name == null || !schema.has("schema")) {
                throw options.invalid("json_schema", "\"name\" and \"schema\"");
            }
            ResponseFormat format = ResponseFormat.builder()
                    .type(ResponseFormatType.JSON)
                    .jsonSchema(JsonSchema.builder()
                            .name(name)
                            .rootElement(JsonRawSchema.from(JsonText.write(schema.map("schema"))))
                            .build())
                    .build();
            return new StructuredOutput(format, schema.flag("strict"));
        }
    }
}
