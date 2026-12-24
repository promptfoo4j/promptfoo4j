package io.github.promptfoo4j.langchain4j;

import dev.langchain4j.model.anthropic.AnthropicChatModel;
import io.github.promptfoo4j.core.ProviderSpec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

final class AnthropicModels {

    private static final String SUPPORTED_IDS = "anthropic:messages:<model> or anthropic:claude-<model>";
    private static final Pattern CLAUDE = Pattern.compile("claude-[a-z0-9].*", Pattern.CASE_INSENSITIVE);
    private static final Pattern CLAUDE_5_OR_LATER = Pattern.compile(
            "claude-(?:[a-z]+-)+(?:[5-9]|[1-9]\\d)(?![a-z0-9])|claude-mythos-preview", Pattern.CASE_INSENSITIVE);
    private static final Pattern CLAUDE_OPUS_4_7_OR_4_8 =
            Pattern.compile("claude-opus-4-[78](?!\\d)", Pattern.CASE_INSENSITIVE);
    private static final double DEFAULT_TEMPERATURE = 0;
    private static final int DEFAULT_MAX_TOKENS = 1024;
    private static final Set<String> OWN_FIELDS = Set.of(
            "model", "messages", "system", "stream", "max_tokens", "temperature", "top_p", "top_k", "stop_sequences",
            "thinking", "output_config", "metadata", "service_tier", "cache_control", "tools", "tool_choice");

    private AnthropicModels() {}

    static ModelSetup configure(ProviderSpec spec, ProviderOptions options) {
        ModelId id = ModelId.parse(spec);
        boolean shorthand = CLAUDE.matcher(id.whole()).matches();
        if (!shorthand && !id.type().equals("messages")) {
            throw ModelId.unsupported(spec, SUPPORTED_IDS);
        }
        String model = ModelId.requireModel(spec, shorthand ? id.whole() : id.rest());

        ApiKey key = options.apiKey("ANTHROPIC_API_KEY");
        Map<String, String> headers = options.textMap("headers");
        List<String> beta = options.texts("beta");
        options.rejectShowThinking();

        ProviderOptions thinking = options.child("thinking");
        String thinkingType = thinking.text("type");
        Integer thinkingBudget = thinking.integer("budget_tokens");
        boolean thinks = thinkingType != null && !thinkingType.equals("disabled");
        Double topP = options.number("top_p");
        // Recent models reject these parameters, and older ones reject them together with thinking or top_p.
        boolean hasDefaultTemperature = !rejectsSampling(model) && !thinks && topP == null;
        Double temperature = hasDefaultTemperature
                ? options.number("temperature", "ANTHROPIC_TEMPERATURE")
                : options.number("temperature");
        if (temperature == null && hasDefaultTemperature) {
            temperature = DEFAULT_TEMPERATURE;
        }

        AnthropicChatModel.AnthropicChatModelBuilder builder = AnthropicChatModel.builder()
                .modelName(model)
                .baseUrl(baseUrl(options))
                .customHeaders(headers)
                .beta(beta == null ? null : String.join(",", beta))
                .timeout(options.timeout())
                .maxRetries(options.integer("maxRetries"))
                .temperature(temperature)
                .topP(topP)
                .topK(options.integer("top_k"))
                .maxTokens(maxTokens(options, model, thinks, thinkingBudget))
                .stopSequences(options.texts("stop_sequences"))
                .thinkingType(thinkingType)
                .thinkingBudgetTokens(thinkingBudget)
                .thinkingDisplay(thinking.text("display"))
                .userId(options.child("metadata").text("user_id"))
                .customParameters(extraFields(options));

        List<String> secrets = new ArrayList<>(headers.values());
        secrets.add(key.orNull());
        return new ModelSetup(() -> builder.apiKey(key.require()).build(), new Secrets(secrets));
    }

    // promptfoo's URL does not include the version, but LangChain4j's does.
    private static String baseUrl(ProviderOptions options) {
        String url = options.text("apiBaseUrl", "ANTHROPIC_BASE_URL");
        return (url == null ? "https://api.anthropic.com" : url.replaceAll("/+$", "")) + "/v1/";
    }

    private static Integer maxTokens(ProviderOptions options, String model, boolean thinks, Integer thinkingBudget) {
        Integer declared = options.integer("max_tokens", "ANTHROPIC_MAX_TOKENS");
        if (declared != null) {
            return declared;
        }
        if (thinkingBudget != null) {
            return thinkingBudget + DEFAULT_MAX_TOKENS;
        }
        // Thinking uses the same limit as the answer.
        return thinks || CLAUDE_5_OR_LATER.matcher(model).find() ? 2 * DEFAULT_MAX_TOKENS : DEFAULT_MAX_TOKENS;
    }

    private static boolean rejectsSampling(String model) {
        return CLAUDE_5_OR_LATER.matcher(model).find() || CLAUDE_OPUS_4_7_OR_4_8.matcher(model).find();
    }

    private static Map<String, Object> extraFields(ProviderOptions options) {
        Map<String, Object> fields = new LinkedHashMap<>(options.extraFields("extra_body", OWN_FIELDS));
        String effort = options.text("effort");
        if (effort != null) {
            fields.put("output_config", Map.of("effort", effort));
        }
        String serviceTier = options.text("service_tier");
        if (serviceTier != null) {
            fields.put("service_tier", serviceTier);
        }
        return fields;
    }
}
