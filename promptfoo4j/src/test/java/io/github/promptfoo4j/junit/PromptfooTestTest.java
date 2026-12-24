package io.github.promptfoo4j.junit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.EvalExecutionException;
import io.github.promptfoo4j.core.EvalResult;
import io.github.promptfoo4j.core.ProviderResponse;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

class PromptfooTestTest {

    private static final AtomicInteger CALLS = new AtomicInteger();

    @BeforeEach
    void resetCalls() {
        CALLS.set(0);
    }

    @Test
    void runsOneTestPerCombination() {
        EngineExecutionResults results = execute(SummaryCase.class);

        assertThat(startedNames(results)).containsExactly(
                "refund request · prompts/v1.txt · echo",
                "refund request · prompts/v2.txt · echo",
                "refund request · prompts/v1.txt · summarizer",
                "refund request · prompts/v2.txt · summarizer");
        assertThat(results.testEvents().succeeded().count()).isEqualTo(4);
    }

    @Test
    void failsTheTestEvenWithoutExplicitAssertion() {
        EngineExecutionResults results = execute(EmptyBodyCase.class);

        assertThat(results.testEvents().succeeded().count()).isEqualTo(1);
        assertThat(failure(results)).isInstanceOf(AssertionError.class).hasMessageContaining("bye");
        assertThat(CALLS).hasValue(2);
    }

    @Test
    void canTurnOffAutomaticFailure() {
        EngineExecutionResults results = execute(ManualCase.class);

        assertThat(results.testEvents().failed().count()).isZero();
        assertThat(CALLS).hasValue(2);
    }

    @Test
    void executionErrorsAlwaysFailTheTest() {
        assertThat(failure(execute(BrokenProviderCase.class)))
                .isInstanceOf(EvalExecutionException.class)
                .hasRootCauseMessage("service down");
    }

    @Test
    void reportsMissingProviderWithoutCallingAnything() {
        assertThat(failure(execute(MissingProviderCase.class)))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("@PromptfooProvider(\"counted\")");
        assertThat(CALLS).hasValue(0);
    }

    @Test
    void reportsMissingFile() {
        assertThat(failure(execute(MissingFileCase.class)))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("nowhere.yaml");
    }

    @Test
    void findsProvidersInEnclosingClass() {
        assertThat(execute(OuterCase.class).testEvents().succeeded().count()).isEqualTo(2);
    }

    @Test
    void assumptionsInProvidersSkipTheTest() {
        EngineExecutionResults results = execute(AssumptionCase.class);

        assertThat(results.testEvents().aborted().count()).isEqualTo(2);
        assertThat(results.testEvents().failed().count()).isZero();
    }

    @Test
    void aMethodCanBeTheJudge() {
        assertThat(execute(JudgeCase.class).testEvents().succeeded().count()).isEqualTo(1);
    }

    @Test
    void assumptionsInTheJudgeSkipTheTest() {
        EngineExecutionResults results = execute(UnavailableJudgeCase.class);

        assertThat(results.testEvents().aborted().count()).isEqualTo(1);
        assertThat(results.testEvents().failed().count()).isZero();
    }

    @Test
    void supportsParallelExecution() {
        EngineExecutionResults results = EngineTestKit.engine("junit-jupiter")
                .configurationParameter("junit.jupiter.execution.parallel.enabled", "true")
                .configurationParameter("junit.jupiter.execution.parallel.mode.default", "concurrent")
                .configurationParameter("junit.jupiter.execution.parallel.config.strategy", "fixed")
                .configurationParameter("junit.jupiter.execution.parallel.config.fixed.parallelism", "2")
                .selectors(selectClass(ParallelCase.class))
                .execute();

        assertThat(results.testEvents().succeeded().count()).isEqualTo(2);
    }

    private static EngineExecutionResults execute(Class<?> testClass) {
        return EngineTestKit.engine("junit-jupiter")
                .selectors(selectClass(testClass))
                .execute();
    }

    private static List<String> startedNames(EngineExecutionResults results) {
        return results.testEvents().started().stream()
                .map(event -> event.getTestDescriptor().getDisplayName())
                .toList();
    }

    private static Throwable failure(EngineExecutionResults results) {
        return results.allEvents().failed().stream()
                .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable())
                .flatMap(Optional::stream)
                .findFirst()
                .orElseThrow();
    }

    static class SummaryCase {

        private String prefix;

        @BeforeEach
        void setUp() {
            prefix = "Summary of ";
        }

        @PromptfooProvider("summarizer")
        String summarize(String prompt, Map<String, Object> vars) {
            return prefix + vars.get("text");
        }

        @PromptfooTest
        void evaluates(EvalResult result) {
            result.assertPassed();
            assertThat(result.output()).doesNotContain("null");
        }
    }

    static class EmptyBodyCase {

        @PromptfooProvider("counted")
        ProviderResponse answer(String prompt) {
            CALLS.incrementAndGet();
            return ProviderResponse.of(prompt);
        }

        @PromptfooTest("failing.yaml")
        void evaluates() {}
    }

    static class ManualCase extends EmptyBodyCase {

        @Override
        void evaluates() {}

        @PromptfooTest(value = "failing.yaml", autoAssert = false)
        void inspects(EvalResult result) {
            assertThat(result.output()).isEqualTo("hello");
        }
    }

    static class BrokenProviderCase {

        @PromptfooProvider("counted")
        String fail() {
            throw new IllegalStateException("service down");
        }

        @PromptfooTest(value = "failing.yaml", autoAssert = false)
        void evaluates(EvalResult result) {}
    }

    static class JudgeCase {

        @PromptfooProvider("judge")
        String judge(String prompt, Map<String, Object> vars) {
            boolean greets = vars.get("output").equals("Hello, Ana") && prompt.contains("greets Ana");
            return "{\"pass\": " + greets + ", \"score\": 0.9}";
        }

        @PromptfooTest("judged.yaml")
        void evaluates(EvalResult result) {
            assertThat(result.score()).isEqualTo(0.9);
        }
    }

    static class UnavailableJudgeCase {

        @PromptfooProvider("judge")
        String judge() {
            Assumptions.assumeTrue(false, "judge not configured");
            return "";
        }

        @PromptfooTest("judged.yaml")
        void evaluates() {}
    }

    static class AssumptionCase {

        @PromptfooProvider("counted")
        String unavailable() {
            Assumptions.assumeTrue(false, "service not configured");
            return "";
        }

        @PromptfooTest("failing.yaml")
        void evaluates(EvalResult result) {}
    }

    static class ParallelCase {

        private static final CyclicBarrier BOTH_RUNNING = new CyclicBarrier(2);

        private String own;

        @BeforeEach
        void setUp() {
            own = "hello bye " + System.identityHashCode(this);
        }

        @PromptfooProvider("counted")
        String answer() throws Exception {
            BOTH_RUNNING.await(10, TimeUnit.SECONDS);
            return own;
        }

        @PromptfooTest("failing.yaml")
        void evaluates(EvalResult result) {
            assertThat(result.output()).isEqualTo(own);
        }
    }

    static class MissingProviderCase {

        @PromptfooTest("failing.yaml")
        void evaluates() {}
    }

    static class MissingFileCase {

        @PromptfooTest("nowhere.yaml")
        void evaluates() {}
    }

    static class OuterCase {

        private final String suffix = "hello bye";

        @PromptfooProvider("counted")
        String answer() {
            return suffix;
        }

        @Nested
        class InnerCase {

            @PromptfooTest(value = "failing.yaml")
            void evaluates(EvalResult result) {}
        }
    }
}
