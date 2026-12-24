package io.github.promptfoo4j.examples.routing;

import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;

class TicketRouterTest {

    private final TicketRouter router = new TicketRouter();

    @PromptfooProvider("router")
    String route(String prompt) {
        return router.route(prompt);
    }

    @PromptfooTest("routing/promptfooconfig.yaml")
    void routesTickets() {}
}
