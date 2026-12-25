package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Report that compares the prompts and providers of an {@link EvalSuite} side by side, as an HTML page that opens
 * without a network connection and as JSON. Immutable.
 *
 * <p>It contains prompts, variables and outputs. The values of environment variables and provider options whose name
 * looks like a credential, such as {@code OPENAI_API_KEY}, are removed.
 */
public final class EvalReport {

    private final String name;
    private final JsonNode data;

    private EvalReport(String name, JsonNode data) {
        this.name = name;
        this.data = data;
    }

    /**
     * Creates a report. Cases of the suite without a result are shown as not run.
     *
     * @param name title of the report, also used in the names of the files. The page shows the package of a name such as
     *     {@code com.example.SummarizerTest#summarizes} apart from the title.
     */
    public static EvalReport of(String name, EvalSuite suite, Collection<EvalResult> results) {
        Objects.requireNonNull(name, "name");
        Map<EvalCase, EvalResult> byCase =
                results.stream().collect(Collectors.toMap(EvalResult::evalCase, Function.identity()));
        ReportData data = ReportData.of(name, Instant.now(), suite.cases(), byCase);
        return new EvalReport(name, new Redactor(suite.cases()).redact(Json.MAPPER.valueToTree(data)));
    }

    /** The data of the report. */
    public String toJson() {
        return data.toPrettyString();
    }

    /** A page with the data, style and script in a single file. */
    public String toHtml() {
        // "<" could close the script element that holds the data. JSON only has it inside strings.
        String json = data.toString().replace("<", "\\u003c");
        return resource("report.html")
                .replace("/*css*/", resource("report.css"))
                .replace("/*js*/", resource("report.js"))
                .replace("/*data*/", json);
    }

    /**
     * Writes {@code <name>.html} and {@code <name>.json}, replacing the files of a previous run. The files of
     * {@code com.example.SummarizerTest#summarizes} are named {@code com.example.SummarizerTest.summarizes}.
     *
     * @return the HTML file
     */
    public Path writeTo(Path directory) throws IOException {
        // "#" starts a fragment in the address of a page.
        String fileName = name.replaceAll("(?<=[\\p{L}\\p{N}_])[#$](?=[\\p{L}_])", ".")
                .replaceAll("[^\\p{L}\\p{N}._-]+", "-");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(fileName + ".json"), toJson());
        return Files.writeString(directory.resolve(fileName + ".html"), toHtml());
    }

    private static String resource(String name) {
        try (InputStream input = EvalReport.class.getResourceAsStream("report/" + name)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
