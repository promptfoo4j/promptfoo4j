package io.github.promptfoo4j.examples.routing;

import java.util.Locale;

/** Chooses the team that handles a support ticket. */
public class TicketRouter {

    public String route(String ticket) {
        String text = ticket.toLowerCase(Locale.ROOT);
        if (text.contains("refund") || text.contains("charged")) {
            return "billing";
        }
        if (text.contains("password") || text.contains("log in")) {
            return "accounts";
        }
        return "support";
    }
}
