package io.github.promptfoo4j.core;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EvalReportTest {

    @TempDir
    Path dir;

    @Test
    void putsPromptsAndProvidersInColumnsAndTestCasesInRows() throws Exception {
        JsonNode data = json("""
                prompts: ["a {{ x }}", "b {{ x }}"]
                providers: [echo, { id: echo, label: second }]
                tests:
                  - description: letters
                    vars: { x: ["1", "2"] }
                    assert: [{ type: contains, value: a }]
                  - vars: { x: 3 }
                    providers: [second]
                """);

        assertThat(data.get("columns").findValuesAsText("provider")).containsExactly("echo", "echo", "second",
                "second");
        assertThat(data.get("columns").findValuesAsText("prompt"))
                .containsExactly("a {{ x }}", "b {{ x }}", "a {{ x }}", "b {{ x }}");
        assertThat(data.at("/columns/0/passed").asInt()).isEqualTo(2);
        assertThat(data.at("/columns/1/passed").asInt()).isZero();
        assertThat(data.at("/columns/1/total").asInt()).isEqualTo(2);
        assertThat(data.at("/columns/0").has("cost")).isFalse();
        assertThat(data.get("rows")).hasSize(3);
        assertThat(data.at("/rows/1/vars/x").asInt()).isEqualTo(2);
        assertThat(data.at("/rows/2/cells").findValuesAsText("column")).containsExactly("2", "3");
        assertThat(data.at("/rows/0/cells/1/runs/0/status").asText()).isEqualTo("FAILED");
        assertThat(data.at("/rows/0/cells/1/runs/0/assertions/0/type").asText()).isEqualTo("contains");
    }

    @Test
    void groupsTheRepetitionsOfACase() throws Exception {
        JsonNode data = json("prompts: [a]\nproviders: [echo]\ntests: [{options: {repeat: 3}}]");

        assertThat(data.get("rows")).hasSize(1);
        assertThat(data.at("/rows/0/cells/0/runs")).hasSize(3);
    }

    @Test
    void keepsIdenticalTestCasesApart() throws Exception {
        assertThat(json("prompts: [a]\nproviders: [echo]\ntests: [{vars: {x: 1}}, {vars: {x: 1}}]")
                .get("rows"))
                .hasSize(2);
    }

    @Test
    void showsCasesWithoutAResultAsNotRun() throws Exception {
        EvalSuite suite = Suites.load(dir, "prompts: [a, b]\nproviders: [echo]");
        EvalResult result = EvalRunner.create(suite, List.of()).run(suite.cases().get(0));

        JsonNode data = Json.MAPPER.readTree(EvalReport.of("r", suite, List.of(result)).toJson());

        assertThat(data.at("/rows/0/cells/1/runs/0/status").asText()).isEqualTo("NOT_RUN");
        assertThat(data.at("/columns/1/total").asInt()).isZero();
    }

    @Test
    void outputsCannotCloseTheDataElement() throws Exception {
        String html = report("prompts: ['</script><script>alert(1)</script><!--']\nproviders: [echo]").toHtml();

        assertThat(html).doesNotContain("alert(1)</script>").contains("\\u003c/script>\\u003cscript>alert(1)");
        assertThat(html).doesNotContain("/*css*/", "/*js*/", "/*data*/");
        assertThat(data(html).at("/rows/0/cells/0/runs/0/output").asText())
                .isEqualTo("</script><script>alert(1)</script><!--");
    }

    @Test
    void loadsNothingFromTheNetwork() throws Exception {
        assertThat(report("prompts: [a]\nproviders: [echo]").toHtml().replace("http://www.w3.org/", ""))
                .contains("default-src 'none'")
                .doesNotContainPattern("(src|href)=[\"']?https?:")
                .doesNotContain("url(http", "@import");
    }

    @Test
    void removesCredentials() throws Exception {
        EvalReport report = report("""
                prompts: ["{{ env.MY_API_KEY }} {{ env.REGION }} option-secret-1"]
                providers: [{ id: recorded, config: { apiKey: option-secret-1, maxTokens: 100 } }]
                env: { MY_API_KEY: "se<cret-1234", REGION: sao-paulo }
                """);

        assertThat(Json.MAPPER.readTree(report.toJson()).at("/rows/0/cells/0/runs/0/output").asText())
                .isEqualTo("[redacted] sao-paulo [redacted]");
        assertThat(report.toHtml()).doesNotContain("cret-1234", "option-secret-1");
    }

    @Test
    void writesBothFiles() throws Exception {
        Path html = report("prompts: [a]\nproviders: [echo]").writeTo(dir.resolve("out/reports"));

        assertThat(html).hasFileName("My-suite.html").isNotEmptyFile();
        assertThat(html.resolveSibling("My-suite.json")).isNotEmptyFile();
    }

    @Test
    void namesTheFilesOfATestMethodWithDots() throws Exception {
        EvalSuite suite = Suites.load(dir, "prompts: [a]\nproviders: [echo]");

        assertThat(EvalReport.of("com.example.Outer$InnerTest#runs", suite, List.of()).writeTo(dir))
                .hasFileName("com.example.Outer.InnerTest.runs.html");
        assertThat(EvalReport.of("Suite #1", suite, List.of()).writeTo(dir)).hasFileName("Suite-1.html");
    }

    @Test
    void theStyleHasEveryClassOfThePage() throws IOException {
        Path resources = Path.of("src/main/resources/io/github/promptfoo4j/core/report");
        String css = Files.readString(resources.resolve("report.css")).replace("\\", "");
        String page =
                Files.readString(resources.resolve("report.html")) + Files.readString(resources.resolve("report.js"));
        Matcher classes = Pattern.compile(
                "(?<![\\w:-])(?:print|pointer-coarse|text|bg|border|divide|ring|font|min-w|max-w|w|px|py|pt|pb|mt|mb|gap|gap-x|gap-y"
                        + "|line-clamp|hover|aria-pressed|has-checked|sm|lg)[-:][a-z][\\w:./\\[\\]()%,-]*(?=[ '\"])")
                .matcher(page.replaceAll("(?s)<style>.*?</style>|content=\"[^\"]*\"", ""));

        assertThat(classes.results().map(match -> match.group()).distinct())
                .hasSizeGreaterThan(20)
                .allSatisfy(name -> assertThat(css).as("run src/main/tailwind/build.sh").contains("." + name));
    }

    private JsonNode json(String yaml) throws IOException {
        return Json.MAPPER.readTree(report(yaml).toJson());
    }

    private EvalReport report(String yaml) {
        EvalSuite suite = Suites.load(dir, yaml);
        EvalRunner runner = EvalRunner.create(suite, List.of(new RecordedFactory()));
        return EvalReport.of(
                "My suite", suite, suite.cases().stream().map(runner::run).toList());
    }

    private static final class RecordedFactory implements ProviderFactory {

        @Override
        public boolean supports(ProviderSpec spec) {
            return spec.id().equals("recorded");
        }

        @Override
        public Provider create(ProviderSpec spec) {
            return request -> ProviderResponse.of(request.prompt());
        }
    }

    private static JsonNode data(String html) throws IOException {
        String start = "<script id=\"data\" type=\"application/json\">";
        int from = html.indexOf(start) + start.length();
        return Json.MAPPER.readTree(html.substring(from, html.indexOf("</script>", from)));
    }
}
