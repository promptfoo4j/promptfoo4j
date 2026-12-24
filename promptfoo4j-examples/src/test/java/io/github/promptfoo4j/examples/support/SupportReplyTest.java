package io.github.promptfoo4j.examples.support;

import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;
import java.util.Map;

class SupportReplyTest {

    private final SupportAssistant assistant = new SupportAssistant();

    @PromptfooProvider("support")
    String reply(Map<String, Object> vars) {
        return assistant.reply((String) vars.get("customer"), (String) vars.get("problem"));
    }

    /** Stands in for a model. It receives the output and the rubric, and answers with a verdict in JSON. */
    @PromptfooProvider("judge")
    String judge(Map<String, Object> vars) {
        boolean apologizes = ((String) vars.get("output")).contains("sorry");
        return """
                {"pass": %s, "score": %s, "reason": "looked for an apology"}
                """.formatted(apologizes, apologizes ? 1 : 0);
    }

    @PromptfooTest("support/promptfooconfig.yaml")
    void repliesPolitely() {}
}
