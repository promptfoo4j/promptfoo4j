package io.github.promptfoo4j.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TemplatesTest {

    private final Templates templates = new Templates(Map.of("REGION", "br"));

    @Test
    void rendersVariablesWithoutEscaping() {
        assertThat(templates.renderPrompt("{{ a }} {{ missing }}|{{ env.REGION }}\n", Map.of("a", "<b> & 'c'")))
                .isEqualTo("<b> & 'c' |br\n");
    }

    @Test
    void rendersControlFlowAndNumbers() {
        assertThat(templates.renderPrompt("{% if n > 1 %}{{ n }}{% endif %}", Map.of("n", 2))).isEqualTo("2");
    }

    @Test
    void rendersInsideJsonPromptsAndKeepsThemValid() {
        assertThat(templates.renderPrompt("[{\"role\":\"user\",\"content\":\"{{a}}\"}]", Map.of("a", "say \"hi\"\n")))
                .isEqualTo("""
                        [
                          {
                            "role": "user",
                            "content": "say \\"hi\\"\\n"
                          }
                        ]""");
    }

    @Test
    void resolvesReferencesBetweenVariables() {
        Map<String, Object> vars = new HashMap<>(Map.of("a", "{{b}}!", "b", "{{ c }}?", "c", "x"));

        assertThat(templates.resolveReferences(vars)).containsEntry("a", "x?!").containsEntry("b", "x?");
    }

    @Test
    void keepsTextWithUnclosedTags() {
        assertThat(templates.renderPrompt("broken {{ a", Map.of("a", "x"))).isEqualTo("broken {{ a");
    }
}
