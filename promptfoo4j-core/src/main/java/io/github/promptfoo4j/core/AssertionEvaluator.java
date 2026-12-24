package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

final class AssertionEvaluator {

    private static final int DEFAULT_LEVENSHTEIN_THRESHOLD = 5;
    private static final Pattern WORD = Pattern.compile("\\S+", Pattern.UNICODE_CHARACTER_CLASS);

    private final EvalContext context;
    private final Map<String, Object> vars;
    private final String output;
    private final double latencyMillis;
    private final Double cost;

    AssertionEvaluator(
            EvalContext context, Map<String, Object> vars, String output, double latencyMillis, Double cost) {
        this.context = context;
        this.vars = vars;
        this.output = output;
        this.latencyMillis = latencyMillis;
        this.cost = cost;
    }

    List<AssertionResult> evaluateAll(List<AssertionSpec> specs) {
        return specs.stream().map(this::evaluate).toList();
    }

    private AssertionResult evaluate(AssertionSpec spec) {
        String metric = spec.metric() == null ? null : context.templates().render(spec.metric(), vars);
        if (spec.type() == AssertionType.ASSERT_SET) {
            List<AssertionResult> children = evaluateAll(spec.children());
            Score score = Score.of(children, spec.threshold());
            return new AssertionResult(
                    spec.typeName(),
                    null,
                    score.passed(),
                    score.value(),
                    spec.weight(),
                    score.reason(),
                    metric,
                    children);
        }
        JsonNode value = spec.value() == null ? null : renderValue(spec.value());
        Outcome outcome = check(spec, value);
        return new AssertionResult(
                spec.typeName(),
                describeExpected(spec, value),
                outcome.passed(),
                outcome.score(),
                spec.weight(),
                outcome.reason(),
                metric,
                List.of());
    }

    private static String describeExpected(AssertionSpec spec, JsonNode value) {
        if (value != null) {
            return Json.write(value);
        }
        return spec.threshold() == null ? null : Json.number(spec.threshold());
    }

    private Outcome check(AssertionSpec spec, JsonNode value) {
        return switch (spec.type()) {
            case CONTAINS -> containsOne(spec, value, false);
            case ICONTAINS -> containsOne(spec, value, true);
            case CONTAINS_ANY -> containsAny(spec, value, false);
            case ICONTAINS_ANY -> containsAny(spec, value, true);
            case CONTAINS_ALL -> containsAll(spec, value, false);
            case ICONTAINS_ALL -> containsAll(spec, value, true);
            case EQUALS -> equalTo(spec, value);
            case STARTS_WITH -> startsWith(spec, value);
            case REGEX -> regex(spec, value);
            case LEVENSHTEIN -> levenshtein(spec, value);
            case WORD_COUNT -> wordCount(spec, value);
            case LATENCY -> latency(spec);
            case COST -> cost(spec);
            case ASSERT_SET -> throw new IllegalStateException("assert-set has no value");
        };
    }

    private Outcome containsOne(AssertionSpec spec, JsonNode value, boolean ignoreCase) {
        String expected = requireText(spec, value);
        boolean found = contains(ignoreCase).test(expected);
        return Outcome.of(spec, found, "contain \"" + expected + "\"");
    }

    private Outcome containsAny(AssertionSpec spec, JsonNode value, boolean ignoreCase) {
        List<String> expected = requireList(spec, value);
        boolean found = expected.stream().anyMatch(contains(ignoreCase));
        return Outcome.of(spec, found, "contain one of " + expected);
    }

    private Outcome containsAll(AssertionSpec spec, JsonNode value, boolean ignoreCase) {
        List<String> expected = requireList(spec, value);
        List<String> missing = expected.stream().filter(contains(ignoreCase).negate()).toList();
        return Outcome.of(spec, missing.isEmpty(), "contain all of " + expected + ", missing " + missing);
    }

    private Predicate<String> contains(boolean ignoreCase) {
        if (!ignoreCase) {
            return output::contains;
        }
        String lowerOutput = output.toLowerCase(Locale.ROOT);
        return item -> lowerOutput.contains(item.toLowerCase(Locale.ROOT));
    }

    private Outcome equalTo(AssertionSpec spec, JsonNode value) {
        boolean equal = value.isContainerNode()
                ? Json.parse(output).filter(actual -> Json.deepEquals(value, actual)).isPresent()
                : Json.text(value).equals(output);
        return Outcome.of(spec, equal, "equal \"" + Json.text(value) + "\"");
    }

    private Outcome startsWith(AssertionSpec spec, JsonNode value) {
        String expected = requireText(spec, value);
        return Outcome.of(spec, output.startsWith(expected), "start with \"" + expected + "\"");
    }

    private Outcome regex(AssertionSpec spec, JsonNode value) {
        if (!value.isTextual() || value.textValue().isEmpty()) {
            throw invalidValue(spec, "a non-empty string");
        }
        try {
            boolean found = Pattern.compile(value.textValue()).matcher(output).find();
            return Outcome.of(spec, found, "match regex \"" + value.textValue() + "\"");
        } catch (PatternSyntaxException e) {
            return new Outcome(false, 0, "Invalid regex pattern: " + e.getMessage());
        }
    }

    private Outcome levenshtein(AssertionSpec spec, JsonNode value) {
        if (!value.isTextual()) {
            throw invalidValue(spec, "a string");
        }
        double threshold = spec.threshold() == null ? DEFAULT_LEVENSHTEIN_THRESHOLD : spec.threshold();
        int distance = Levenshtein.distance(output, value.textValue());
        return atMost(spec, distance, threshold, "Levenshtein distance " + distance);
    }

    private Outcome wordCount(AssertionSpec spec, JsonNode value) {
        long count = WORD.matcher(output).results().count();
        if (value.isObject()) {
            Double min = AssertionParser.number(value, "min", spec.typeName());
            Double max = AssertionParser.number(value, "max", spec.typeName());
            if (min == null && max == null) {
                throw invalidValue(spec, "a \"min\" and/or a \"max\"");
            }
            if (min != null && max != null && min > max) {
                throw invalidValue(spec, "a \"min\" that is not greater than \"max\"");
            }
            boolean inRange = (min == null || count >= min) && (max == null || count <= max);
            return Outcome.of(spec, inRange, "have a word count in " + value + ", but it has " + count);
        }
        double expected = parseCount(spec, value);
        String text = "have " + Json.number(expected) + " words, but it has " + count;
        return Outcome.of(spec, count == expected, text);
    }

    private static double parseCount(AssertionSpec spec, JsonNode value) {
        try {
            return Double.parseDouble(Json.text(value));
        } catch (NumberFormatException e) {
            throw invalidValue(spec, "a number or an object with \"min\" and/or \"max\"");
        }
    }

    private Outcome latency(AssertionSpec spec) {
        String subject = "Latency " + Math.round(latencyMillis) + "ms";
        return atMost(spec, latencyMillis, spec.threshold(), subject);
    }

    private Outcome cost(AssertionSpec spec) {
        if (cost == null) {
            throw new IllegalArgumentException("\"cost\" requires a provider that reports its cost");
        }
        if (spec.threshold() == null) {
            return new Outcome(true, cost, "Cost: $" + Json.number(cost));
        }
        return atMost(spec, cost, spec.threshold(), "Cost $" + Json.number(cost));
    }

    private static Outcome atMost(AssertionSpec spec, double actual, double threshold, String subject) {
        boolean passed = actual <= threshold != spec.inverse();
        String relation = spec.inverse() ? " is within threshold " : " exceeds threshold ";
        return new Outcome(passed, passed ? 1 : 0, passed ? "Assertion passed" : subject + relation + Json.number(threshold));
    }

    private JsonNode renderValue(JsonNode value) {
        if (value.isTextual()) {
            return renderText(value.textValue());
        }
        if (value.isArray()) {
            ArrayNode rendered = Json.MAPPER.createArrayNode();
            value.forEach(item -> rendered.add(item.isTextual() ? renderText(item.textValue()) : item));
            return rendered;
        }
        return value;
    }

    private JsonNode renderText(String text) {
        if (!FileLoader.isReference(text)) {
            return Json.MAPPER.getNodeFactory().textNode(context.templates().render(text, vars));
        }
        return FileLoader.extension(text).equals("txt")
                ? Json.MAPPER.getNodeFactory().textNode(context.files().read(text, "assert").strip())
                : context.files().readTree(text, "assert");
    }

    private static String requireText(AssertionSpec spec, JsonNode value) {
        if (!value.isNumber() && (!value.isTextual() || value.textValue().isEmpty())) {
            throw invalidValue(spec, "a non-empty string or a number");
        }
        return Json.text(value);
    }

    private static List<String> requireList(AssertionSpec spec, JsonNode value) {
        if (value.isTextual() && !value.textValue().isEmpty()) {
            return CommaSeparatedValues.parse(value.textValue());
        }
        if (!value.isArray()) {
            throw invalidValue(spec, "a list or a comma-separated string");
        }
        List<String> items = new ArrayList<>();
        value.forEach(item -> items.add(Json.text(item)));
        return items;
    }

    private static IllegalArgumentException invalidValue(AssertionSpec spec, String expected) {
        return new IllegalArgumentException("\"" + spec.typeName() + "\" requires " + expected);
    }

    private record Outcome(boolean passed, double score, String reason) {

        static Outcome of(AssertionSpec spec, boolean matched, String expectation) {
            boolean passed = matched != spec.inverse();
            String reason = passed
                    ? "Assertion passed"
                    : "Expected output " + (spec.inverse() ? "not " : "") + "to " + expectation;
            return new Outcome(passed, passed ? 1 : 0, reason);
        }
    }
}
