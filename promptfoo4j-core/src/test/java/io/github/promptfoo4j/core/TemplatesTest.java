package io.github.promptfoo4j.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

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

    // Expected values were produced by JSON.stringify(value, null, indent) in Node.
    @Test
    void dumpsLikeJsonStringify() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("id", 7);
        order.put("price", 1.5e-5);
        order.put("total", 1e10);
        order.put("note", "\"hi\"\n\u0001é</b>");
        order.put("tags", List.of("a", List.of()));
        order.put("empty", Map.of());
        order.put("none", null);

        assertThat(templates.render("{{ order | dump }}", Map.of("order", order)))
                .isEqualTo("{\"id\":7,\"price\":0.000015,\"total\":10000000000,"
                        + "\"note\":\"\\\"hi\\\"\\n\\u0001é</b>\",\"tags\":[\"a\",[]],\"empty\":{},\"none\":null}");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            dump(2)       | {\\n  "a": [\\n    1\\n  ]\\n}
            dump('--')    | {\\n--"a": [\\n----1\\n--]\\n}
            dump(0)       | {"a":[1]}
            dump('')      | {"a":[1]}
            dump(2.9)     | {\\n  "a": [\\n    1\\n  ]\\n}
            """)
    void dumpAcceptsAnIndentation(String filter, String expected) {
        assertThat(templates.render("{{ v | " + filter + " }}", Map.of("v", Map.of("a", List.of(1)))))
                .isEqualTo(expected.replace("\\n", "\n"));
    }

    @Test
    void limitsTheIndentationToTenCharacters() {
        assertThat(templates.render("{{ v | dump(12) }}", Map.of("v", List.of(1))))
                .isEqualTo("[\n" + " ".repeat(10) + "1\n]");
        assertThat(templates.render("{{ v | dump('abcdefghijkl') }}", Map.of("v", List.of(1))))
                .isEqualTo("[\nabcdefghij1\n]");
    }

    @Test
    void dumpsScalarsAndNestedValues() {
        Map<String, Object> vars = Map.of("text", "a", "user", Map.of("age", 3));

        assertThat(templates.render("{{ text | dump | safe }} {{ user.age | dump }} {{ user.name | dump }}", vars))
                .isEqualTo("\"a\" 3 null");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{{ a | shout }}",
        "{{ a | upper | shout | lower }}",
        "{% for i in [1] %}{{ i | shout }}{% endfor %}",
        "{% if a | shout %}x{% endif %}"
    })
    void rejectsUnknownFiltersByName(String template) {
        assertThatThrownBy(() -> templates.render(template, Map.of("a", "x")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cannot render template: unknown filter \"shout\"");
    }

    @Test
    void rendersListsDifferentlyFromNunjucks() {
        assertThat(templates.render("{{ v }}", Map.of("v", List.of("a", "b")))).isEqualTo("[a, b]");
    }

    @Test
    void ignoresUnknownFiltersInBranchesThatDoNotRun() {
        assertThat(templates.render("{% if a %}{{ a | shout }}{% endif %}ok", Map.of())).isEqualTo("ok");
    }
}
