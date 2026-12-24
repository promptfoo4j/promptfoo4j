package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;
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
    private final OptionalDouble cost;
    private final RubricGrader grader;

    AssertionEvaluator(
            EvalContext context,
            Map<String, Object> vars,
            String output,
            double latencyMillis,
            OptionalDouble cost,
            RubricGrader grader) {
        this.context = context;
        this.vars = vars;
        this.output = output;
        this.latencyMillis = latencyMillis;
        this.cost = cost;
        this.grader = grader;
    }

    List<AssertionResult> evaluateAll(List<AssertionSpec> specs) throws Exception {
        List<AssertionResult> results = new ArrayList<>();
        for (AssertionSpec spec : specs) {
            results.add(evaluate(spec));
        }
        return results;
    }

    private AssertionResult evaluate(AssertionSpec spec) throws Exception {
        String metric = spec.metric() == null ? null : context.templates().render(spec.metric(), vars);
        if (spec.type() == AssertionType.ASSERT_SET) {
            return AssertionResult.set(spec, metric, evaluateAll(spec.children()));
        }
        JsonNode value = spec.value() == null ? null : renderValue(spec.value());
        return AssertionResult.single(spec, describeExpected(spec, value), metric, check(spec, value));
    }

    private static String describeExpected(AssertionSpec spec, JsonNode value) {
        if (value != null) {
            return Json.write(value);
        }
        return spec.threshold() == null ? null : Json.number(spec.threshold());
    }

    private Score check(AssertionSpec spec, JsonNode value) throws Exception {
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
            case LLM_RUBRIC -> grader.grade(spec, value, output, vars);
            case ASSERT_SET -> throw new IllegalStateException("assert-set has no value");
        };
    }

    private Score containsOne(AssertionSpec spec, JsonNode value, boolean ignoreCase) {
        String expected = requireText(spec, value);
        boolean found = contains(ignoreCase).test(expected);
        return score(spec, found, "contain \"" + expected + "\"");
    }

    private Score containsAny(AssertionSpec spec, JsonNode value, boolean ignoreCase) {
        List<String> expected = requireList(spec, value);
        boolean found = expected.stream().anyMatch(contains(ignoreCase));
        return score(spec, found, "contain one of " + expected);
    }

    private Score containsAll(AssertionSpec spec, JsonNode value, boolean ignoreCase) {
        List<String> expected = requireList(spec, value);
        List<String> missing = expected.stream().filter(contains(ignoreCase).negate()).toList();
        return score(spec, missing.isEmpty(), "contain all of " + expected + ", missing " + missing);
    }

    private Predicate<String> contains(boolean ignoreCase) {
        if (!ignoreCase) {
            return output::contains;
        }
        String lowerOutput = output.toLowerCase(Locale.ROOT);
        return item -> lowerOutput.contains(item.toLowerCase(Locale.ROOT));
    }

    private Score equalTo(AssertionSpec spec, JsonNode value) {
        boolean equal = value.isContainerNode()
                ? Json.parse(output).filter(actual -> Json.deepEquals(value, actual)).isPresent()
                : Json.text(value).equals(output);
        return score(spec, equal, "equal \"" + Json.text(value) + "\"");
    }

    private Score startsWith(AssertionSpec spec, JsonNode value) {
        String expected = requireText(spec, value);
        return score(spec, output.startsWith(expected), "start with \"" + expected + "\"");
    }

    private Score regex(AssertionSpec spec, JsonNode value) {
        if (!value.isTextual() || value.textValue().isEmpty()) {
            throw invalidValue(spec, "a non-empty string");
        }
        try {
            boolean found = Pattern.compile(value.textValue()).matcher(output).find();
            return score(spec, found, "match regex \"" + value.textValue() + "\"");
        } catch (PatternSyntaxException e) {
            return new Score(false, 0, "Invalid regex pattern: " + e.getMessage());
        }
    }

    private Score levenshtein(AssertionSpec spec, JsonNode value) {
        if (!value.isTextual()) {
            throw invalidValue(spec, "a string");
        }
        double threshold = spec.threshold() == null ? DEFAULT_LEVENSHTEIN_THRESHOLD : spec.threshold();
        int distance = Levenshtein.distance(output, value.textValue());
        return atMost(spec, distance, threshold, "Levenshtein distance " + distance);
    }

    private Score wordCount(AssertionSpec spec, JsonNode value) {
        long count = WORD.matcher(output).results().count();
        if (value.isObject()) {
            Double min = Nodes.number(value, "min", spec.typeName());
            Double max = Nodes.number(value, "max", spec.typeName());
            if (min == null && max == null) {
                throw invalidValue(spec, "a \"min\" and/or a \"max\"");
            }
            if (min != null && max != null && min > max) {
                throw invalidValue(spec, "a \"min\" that is not greater than \"max\"");
            }
            boolean inRange = (min == null || count >= min) && (max == null || count <= max);
            return score(spec, inRange, "have a word count in " + value + ", but it has " + count);
        }
        double expected = parseCount(spec, value);
        String text = "have " + Json.number(expected) + " words, but it has " + count;
        return score(spec, count == expected, text);
    }

    private static double parseCount(AssertionSpec spec, JsonNode value) {
        try {
            return Double.parseDouble(Json.text(value));
        } catch (NumberFormatException e) {
            throw invalidValue(spec, "a number or an object with \"min\" and/or \"max\"");
        }
    }

    private Score latency(AssertionSpec spec) {
        String subject = "Latency " + Math.round(latencyMillis) + "ms";
        return atMost(spec, latencyMillis, spec.threshold(), subject);
    }

    private Score cost(AssertionSpec spec) {
        double dollars = cost.orElseThrow(
                () -> new IllegalArgumentException("\"cost\" requires a provider that reports its cost"));
        if (spec.threshold() == null) {
            return new Score(true, dollars, "Cost: $" + Json.number(dollars));
        }
        return atMost(spec, dollars, spec.threshold(), "Cost $" + Json.number(dollars));
    }

    private static Score atMost(AssertionSpec spec, double actual, double threshold, String subject) {
        boolean passed = actual <= threshold != spec.inverse();
        String relation = spec.inverse() ? " is within threshold " : " exceeds threshold ";
        return new Score(passed, passed ? 1 : 0,
                passed ? "Assertion passed" : subject + relation + Json.number(threshold));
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

    private static Score score(AssertionSpec spec, boolean matched, String expectation) {
        boolean passed = matched != spec.inverse();
        String reason = passed
                ? "Assertion passed"
                : "Expected output " + (spec.inverse() ? "not " : "") + "to " + expectation;
        return new Score(passed, passed ? 1 : 0, reason);
    }
}
