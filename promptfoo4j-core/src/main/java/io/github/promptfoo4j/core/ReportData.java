package io.github.promptfoo4j.core;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

@JsonInclude(JsonInclude.Include.NON_NULL)
record ReportData(String name, String generatedAt, List<Column> columns, List<Row> rows) {

    static ReportData of(String name, Instant generatedAt, List<EvalCase> cases, Map<EvalCase, EvalResult> results) {
        Map<ColumnKey, Integer> columnIndexes = new LinkedHashMap<>();
        Map<RowKey, Map<Integer, List<Run>>> rows = new LinkedHashMap<>();
        Map<TestSpec, Integer> testIds = new IdentityHashMap<>();
        for (EvalCase evalCase : cases) {
            Integer column = columnIndexes.computeIfAbsent(
                    new ColumnKey(evalCase.prompt(), evalCase.provider()), key -> columnIndexes.size());
            Integer test = testIds.computeIfAbsent(evalCase.test(), key -> testIds.size());
            rows.computeIfAbsent(
                            new RowKey(test, evalCase.test().description(), evalCase.vars()),
                            key -> new LinkedHashMap<>())
                    .computeIfAbsent(column, key -> new ArrayList<>())
                    .add(Run.of(results.get(evalCase)));
        }
        List<Column> columns = columnIndexes.entrySet().stream()
                .map(entry -> Column.of(entry.getKey(), runs(rows, entry.getValue())))
                .toList();
        return new ReportData(
                name,
                generatedAt.toString(),
                columns,
                rows.entrySet().stream()
                        .map(entry -> new Row(
                                entry.getKey().description(),
                                entry.getKey().vars(),
                                entry.getValue().entrySet().stream()
                                        .map(cell -> new Cell(cell.getKey(), cell.getValue()))
                                        .toList()))
                        .toList());
    }

    private static List<Run> runs(Map<RowKey, Map<Integer, List<Run>>> rows, int column) {
        return rows.values().stream()
                .flatMap(cells -> cells.getOrDefault(column, List.of()).stream())
                .toList();
    }

    private static Double orNull(OptionalDouble value) {
        return value.isPresent() ? value.getAsDouble() : null;
    }

    private record ColumnKey(Prompt prompt, ProviderSpec provider) {}

    private record RowKey(int test, String description, Map<String, Object> vars) {}

    enum Status {
        PASSED,
        FAILED,
        ERROR,
        NOT_RUN
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Column(
            String prompt,
            String provider,
            String providerId,
            long passed,
            long total,
            Double averageScore,
            Double cost,
            Double averageCost,
            Double averageLatencyMs) {

        static Column of(ColumnKey key, List<Run> runs) {
            List<Double> costs = runs.stream().map(Run::cost).filter(cost -> cost != null).toList();
            return new Column(
                    key.prompt().label(),
                    key.provider().displayName(),
                    key.provider().id(),
                    runs.stream().filter(run -> run.status() == Status.PASSED).count(),
                    runs.stream().filter(run -> run.status() != Status.NOT_RUN).count(),
                    average(runs.stream().map(Run::score).toList()),
                    costs.isEmpty() ? null : costs.stream().mapToDouble(Double::doubleValue).sum(),
                    average(costs),
                    average(runs.stream().map(Run::latencyMs).toList()));
        }

        private static Double average(List<Double> values) {
            return orNull(values.stream().filter(value -> value != null).mapToDouble(Double::doubleValue).average());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Row(String description, Map<String, Object> vars, List<Cell> cells) {}

    record Cell(int column, List<Run> runs) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Run(
            Status status,
            Double score,
            String reason,
            Double latencyMs,
            Double cost,
            String prompt,
            String output,
            String error,
            List<Check> assertions) {

        static Run of(EvalResult result) {
            if (result == null) {
                return new Run(Status.NOT_RUN, null, null, null, null, null, null, null, null);
            }
            if (result.hasError()) {
                Throwable error = result.error().orElseThrow();
                Throwable cause = error.getCause() != null ? error.getCause() : error;
                String message = cause.getClass().getSimpleName() + ": " + cause.getMessage();
                return new Run(Status.ERROR, null, null, null, null, null, null, message, null);
            }
            return new Run(
                    result.passed() ? Status.PASSED : Status.FAILED,
                    result.score(),
                    result.reason(),
                    result.latency().toNanos() / 1e6,
                    orNull(result.cost()),
                    result.prompt(),
                    result.output(),
                    null,
                    result.assertions().stream().map(Check::of).toList());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    record Check(
            String type,
            String expected,
            String metric,
            boolean passed,
            double score,
            double weight,
            String reason,
            List<Check> children) {

        static Check of(AssertionResult result) {
            return new Check(
                    result.type(),
                    result.expected().orElse(null),
                    result.metric().orElse(null),
                    result.passed(),
                    result.score(),
                    result.weight(),
                    result.reason(),
                    result.children().stream().map(Check::of).toList());
        }
    }
}
