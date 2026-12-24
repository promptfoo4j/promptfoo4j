package io.github.promptfoo4j.langchain4j;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.StreamSupport;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;
import org.snakeyaml.engine.v2.exceptions.YamlEngineException;

final class ChatPrompt {

    private static final ObjectMapper MAPPER =
            new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private static final Pattern LOOKS_LIKE_CONVERSATION =
            Pattern.compile("^\\s*\\[\\s*\\{\\s*\"(role|content)\"\\s*:");

    private ChatPrompt() {}

    static List<ChatMessage> parse(String prompt) {
        JsonNode json = read(prompt);
        if (!isConversation(json)) {
            return List.of(UserMessage.from(prompt));
        }
        List<ChatMessage> messages = new ArrayList<>();
        for (int i = 0; i < json.size(); i++) {
            messages.add(message(json.get(i), "[" + i + "]"));
        }
        return messages;
    }

    private static JsonNode read(String prompt) {
        if (prompt.stripLeading().startsWith("- role:")) {
            try {
                return MAPPER.valueToTree(new Load(LoadSettings.builder().build()).loadFromString(prompt));
            } catch (YamlEngineException e) {
                throw new IllegalArgumentException("the chat prompt is not valid YAML: " + e.getMessage(), e);
            }
        }
        try {
            return MAPPER.readTree(prompt);
        } catch (JsonProcessingException e) {
            if (LOOKS_LIKE_CONVERSATION.matcher(prompt).find()) {
                throw new IllegalArgumentException("the chat prompt is not valid JSON: " + e.getOriginalMessage(), e);
            }
            return MAPPER.missingNode();
        }
    }

    private static boolean isConversation(JsonNode json) {
        return json.isArray() && StreamSupport.stream(json.spliterator(), false).anyMatch(item -> item.has("role"));
    }

    private static ChatMessage message(JsonNode item, String path) {
        checkKeys(item, path, Set.of("role", "content"));
        String role = item.path("role").asText("");
        List<Content> parts = parts(item.path("content"), path + ".content");
        return switch (role) {
            case "system", "developer" -> SystemMessage.from(join(parts));
            case "user" -> UserMessage.from(parts);
            case "assistant" -> AiMessage.from(join(parts));
            case "" -> throw new IllegalArgumentException("chat prompt " + path + ".role: a role is required");
            default -> throw unsupported(path + ".role", role);
        };
    }

    private static List<Content> parts(JsonNode content, String path) {
        if (content.isTextual()) {
            return List.of(TextContent.from(content.textValue()));
        }
        if (!content.isArray() || content.isEmpty()) {
            throw new IllegalArgumentException("chat prompt " + path + ": expected a text or a list");
        }
        List<Content> parts = new ArrayList<>();
        for (int i = 0; i < content.size(); i++) {
            JsonNode part = content.get(i);
            String partPath = path + "[" + i + "]";
            if (!part.path("type").asText("").equals("text")) {
                throw unsupported(partPath + ".type", part.path("type").asText(""));
            }
            checkKeys(part, partPath, Set.of("type", "text"));
            parts.add(TextContent.from(part.path("text").asText()));
        }
        return parts;
    }

    private static String join(List<Content> parts) {
        return String.join("\n", parts.stream().map(part -> ((TextContent) part).text()).toList());
    }

    private static void checkKeys(JsonNode object, String path, Set<String> supported) {
        for (Iterator<String> names = object.fieldNames(); names.hasNext();) {
            String name = names.next();
            if (!supported.contains(name)) {
                throw unsupported(path + "." + name, name);
            }
        }
    }

    private static IllegalArgumentException unsupported(String path, String feature) {
        return new IllegalArgumentException(
                "chat prompt " + path + ": \"" + feature + "\" is not supported by the Java engine");
    }
}
