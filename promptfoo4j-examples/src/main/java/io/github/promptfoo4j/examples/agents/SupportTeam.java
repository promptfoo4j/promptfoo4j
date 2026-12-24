package io.github.promptfoo4j.examples.agents;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/** Two agents that work in sequence: one finds the topic of a ticket, and the other writes the reply. */
public interface SupportTeam {

    @Agent
    String answer(@V("ticket") String ticket);

    static SupportTeam create(ChatModel model) {
        return AgenticServices.sequenceBuilder(SupportTeam.class)
                .subAgents(
                        AgenticServices.agentBuilder(Classifier.class).chatModel(model).build(),
                        AgenticServices.agentBuilder(Writer.class).chatModel(model).build())
                .outputKey("reply")
                .build();
    }

    interface Classifier {

        @Agent(value = "Finds the topic of a ticket", outputKey = "topic")
        @UserMessage("Answer with one word: billing or delivery. Ticket: {{ticket}}")
        String classify(@V("ticket") String ticket);
    }

    interface Writer {

        @Agent(value = "Writes the reply to a ticket", outputKey = "reply")
        @UserMessage("Write a reply from the {{topic}} team. Ticket: {{ticket}}")
        String write(@V("topic") String topic, @V("ticket") String ticket);
    }
}
