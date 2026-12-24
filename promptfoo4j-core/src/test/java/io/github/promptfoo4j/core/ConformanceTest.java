package io.github.promptfoo4j.core;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicContainer;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/** Compares this engine with the results of promptfoo that src/test/conformance/record.mjs records. */
class ConformanceTest {

    private static final Path CASES = Path.of("src/test/resources/conformance");
    private static final JsonNode DIVERGENCES = readYaml(CASES.resolve("expected/divergences.yaml"));
    private static final double TOLERANCE = 1e-9;

    @TestFactory
    Stream<DynamicContainer> givesTheSameResultsAsPromptfoo() throws IOException {
        try (Stream<Path> files = Files.list(CASES)) {
            return files.filter(file -> file.toString().endsWith(".yaml")).sorted().toList().stream()
                    .map(ConformanceTest::compare);
        }
    }

    private static DynamicContainer compare(Path file) {
        String name = file.getFileName().toString().replace(".yaml", "");
        JsonNode expected = read(CASES.resolve("expected/" + name + ".json"));
        JsonNode divergences = DIVERGENCES.path(name);
        EvalSuite suite = EvalSuite.load(file);
        EvalRunner runner = EvalRunner.create(suite, List.of());
        List<DynamicTest> tests = new ArrayList<>();
        tests.add(DynamicTest.dynamicTest(
                "number of combinations", () -> assertThat(suite.cases()).hasSize(expected.size())));
        tests.add(DynamicTest.dynamicTest("known divergences exist", () -> assertThat(names(expected))
                .containsAll(() -> divergences.fieldNames())));
        for (int i = 0; i < Math.min(expected.size(), suite.cases().size()); i++) {
            EvalCase evalCase = suite.cases().get(i);
            JsonNode recorded = expected.get(i);
            tests.add(DynamicTest.dynamicTest(
                    evalCase.displayName(),
                    () -> compare(recorded, simplify(runner.run(evalCase)),
                            isDivergence(divergences.get(nameOf(recorded))))));
        }
        return DynamicContainer.dynamicContainer(name, tests);
    }

    private static void compare(JsonNode expected, JsonNode actual, boolean isDivergence) {
        List<String> differences = differences(expected, actual);
        if (isDivergence) {
            assertThat(differences).as("remove it from divergences.yaml, because it is now equal").isNotEmpty();
        } else {
            assertThat(differences).as("promptfoo: %s%nJava: %s", expected, actual).isEmpty();
        }
    }

    private static boolean isDivergence(JsonNode divergence) {
        return divergence != null
                && Runtime.version().feature() <= divergence.path("lastJava").asInt(Integer.MAX_VALUE);
    }

    private static List<String> names(JsonNode results) {
        List<String> names = new ArrayList<>();
        results.forEach(result -> names.add(nameOf(result)));
        return names;
    }

    private static String nameOf(JsonNode result) {
        return result.has("description")
                ? result.get("description").asText()
                : result.path("promptLabel").asText();
    }

    private static List<String> differences(JsonNode expected, JsonNode actual) {
        List<String> differences = new ArrayList<>();
        for (String field : List.of("description", "promptLabel", "provider", "status", "output")) {
            boolean isCompared = !field.equals("output") || !expected.path("status").asText().equals("ERROR");
            if (isCompared && !expected.path(field).equals(actual.path(field))) {
                differences.add(field);
            }
        }
        if (Math.abs(expected.path("score").asDouble() - actual.path("score").asDouble()) > TOLERANCE) {
            differences.add("score");
        }
        if (expected.path("assertions").size() != actual.path("assertions").size()) {
            differences.add("number of assertions");
            return differences;
        }
        for (int i = 0; i < expected.path("assertions").size(); i++) {
            JsonNode a = expected.get("assertions").get(i);
            JsonNode b = actual.get("assertions").get(i);
            if (a.get("pass").asBoolean() != b.get("pass").asBoolean()
                    || Math.abs(a.get("score").asDouble() - b.get("score").asDouble()) > TOLERANCE) {
                differences.add("assertion " + (i + 1));
            }
        }
        return differences;
    }

    private static JsonNode simplify(EvalResult result) {
        EvalCase evalCase = result.evalCase();
        ObjectNode node = Json.MAPPER.createObjectNode();
        if (evalCase.test().description() != null) {
            node.put("description", evalCase.test().description());
        }
        node.put("provider", evalCase.provider().label().orElse(evalCase.provider().id()));
        if (!evalCase.prompt().label().contains("/")) {
            node.put("promptLabel", evalCase.prompt().label());
        }
        if (result.hasError()) {
            return node.put("status", "ERROR").put("error", result.error().orElseThrow().getMessage());
        }
        node.put("output", result.output());
        node.put("status", result.passed() ? "PASSED" : "FAILED").put("score", result.score());
        ArrayNode assertions = node.putArray("assertions");
        result.assertions().stream()
                .flatMap(ConformanceTest::withChildren)
                .forEach(assertion -> assertions.addObject().put("pass", assertion.passed()).put("score",
                        assertion.score()));
        return node;
    }

    // promptfoo lists the assertions of a set after the set.
    private static Stream<AssertionResult> withChildren(AssertionResult result) {
        return Stream.concat(Stream.of(result), result.children().stream());
    }

    private static JsonNode readYaml(Path file) {
        try {
            return FileLoader.parseYaml(Files.readString(file), file.toString());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static JsonNode read(Path file) {
        try {
            return Json.MAPPER.readTree(file.toFile());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
