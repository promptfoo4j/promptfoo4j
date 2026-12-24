package io.github.promptfoo4j.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TemplatesTest {

    @TempDir
    Path dir;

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
    void usesTheEngineInTheClassPath() throws Exception {
        assertThat(withServices(List.of(UpperCaseEngine.class), () -> new Templates(Map.of("REGION", "br"))
                        .renderPrompt("a {{ x }}", Map.of("x", "{{ y }}", "y", 1))))
                .isEqualTo("A {{ X }} [REGION=br, vars=[env, x, y]]");
    }

    @Test
    void rejectsMoreThanOneEngine() {
        assertThatThrownBy(() -> withServices(
                        List.of(UpperCaseEngine.class, FailingEngine.class), () -> new Templates(Map.of())))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("more than one template engine")
                .hasMessageContaining(UpperCaseEngine.class.getName())
                .hasMessageContaining(FailingEngine.class.getName());
    }

    @Test
    void reportsTheErrorsOfTheEngine() {
        assertThatThrownBy(() -> withServices(
                        List.of(FailingEngine.class), () -> new Templates(Map.of()).render("a", Map.of())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cannot render template: broken")
                .hasCauseInstanceOf(IllegalStateException.class);
    }

    public static final class UpperCaseEngine implements TemplateEngine {

        @Override
        public String render(String template, Map<String, Object> vars) {
            return template.toUpperCase() + " [REGION=" + ((Map<?, ?>) vars.get("env")).get("REGION") + ", vars="
                    + new TreeSet<>(vars.keySet()) + "]";
        }
    }

    public static final class FailingEngine implements TemplateEngine {

        @Override
        public String render(String template, Map<String, Object> vars) {
            throw new IllegalStateException("broken");
        }
    }

    private <T> T withServices(List<Class<?>> engines, Callable<T> action) throws Exception {
        Path services = Files.createDirectories(dir.resolve("META-INF/services"));
        Files.write(
                services.resolve(TemplateEngine.class.getName()),
                engines.stream().map(Class::getName).toList());
        Thread thread = Thread.currentThread();
        ClassLoader original = thread.getContextClassLoader();
        try (URLClassLoader loader = new URLClassLoader(new URL[] {dir.toUri().toURL()}, original)) {
            thread.setContextClassLoader(loader);
            return action.call();
        } finally {
            thread.setContextClassLoader(original);
        }
    }

    @Test
    void ignoresUnknownFiltersInBranchesThatDoNotRun() {
        assertThat(templates.render("{% if a %}{{ a | shout }}{% endif %}ok", Map.of())).isEqualTo("ok");
    }
}
