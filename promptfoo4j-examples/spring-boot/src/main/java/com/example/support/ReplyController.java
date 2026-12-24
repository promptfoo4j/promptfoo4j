package com.example.support;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReplyController {

    private final SupportAssistant assistant;

    public ReplyController(SupportAssistant assistant) {
        this.assistant = assistant;
    }

    @PostMapping("/replies")
    public Reply reply(@RequestBody Ticket ticket) {
        return new Reply(assistant.reply(ticket.customer(), ticket.problem()));
    }

    public record Ticket(String customer, String problem) {}

    public record Reply(String text) {}
}
