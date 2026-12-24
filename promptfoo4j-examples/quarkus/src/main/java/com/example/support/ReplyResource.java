package com.example.support;

import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;

@Path("/replies")
public class ReplyResource {

    private final SupportAssistant assistant;

    public ReplyResource(SupportAssistant assistant) {
        this.assistant = assistant;
    }

    @POST
    public Reply reply(Ticket ticket) {
        return new Reply(assistant.reply(ticket.customer(), ticket.problem()));
    }

    public record Ticket(String customer, String problem) {}

    public record Reply(String text) {}
}
