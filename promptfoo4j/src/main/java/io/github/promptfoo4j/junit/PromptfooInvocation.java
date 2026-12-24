package io.github.promptfoo4j.junit;

import io.github.promptfoo4j.core.EvalCase;
import io.github.promptfoo4j.core.EvalExecutionException;
import io.github.promptfoo4j.core.EvalResult;
import io.github.promptfoo4j.core.EvalRunner;
import java.util.List;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.Extension;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.jupiter.api.extension.TestTemplateInvocationContext;
import org.opentest4j.TestAbortedException;

final class PromptfooInvocation
        implements TestTemplateInvocationContext, ParameterResolver, BeforeTestExecutionCallback,
        AfterTestExecutionCallback {

    private final EvalCase evalCase;
    private final EvalRunner runner;
    private final TestInstanceHolder instances;
    private final boolean autoAssert;
    private final ReportWriter report;
    private EvalResult result;

    PromptfooInvocation(
            EvalCase evalCase,
            EvalRunner runner,
            TestInstanceHolder instances,
            boolean autoAssert,
            ReportWriter report) {
        this.evalCase = evalCase;
        this.runner = runner;
        this.instances = instances;
        this.autoAssert = autoAssert;
        this.report = report;
    }

    @Override
    public String getDisplayName(int invocationIndex) {
        return evalCase.displayName();
    }

    @Override
    public List<Extension> getAdditionalExtensions() {
        return List.of(this);
    }

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == EvalResult.class
                && parameter.getDeclaringExecutable().equals(context.getTestMethod().orElse(null));
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        return result;
    }

    // Runs after @BeforeEach. JUnit would report an aborted parameter resolution as a failure.
    @Override
    public void beforeTestExecution(ExtensionContext context) {
        result = instances.callWith(context.getRequiredTestInstances(), () -> runner.run(evalCase));
        if (!isAborted(result)) {
            report.add(result);
        }
        result.error().ifPresent(PromptfooInvocation::rethrow);
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        if (autoAssert && context.getExecutionException().isEmpty()) {
            result.assertPassed();
        }
    }

    private static boolean isAborted(EvalResult result) {
        return result.error()
                .filter(error -> error.getCause() instanceof TestAbortedException)
                .isPresent();
    }

    private static void rethrow(EvalExecutionException error) {
        if (error.getCause() instanceof TestAbortedException aborted) {
            throw aborted;
        }
        throw error;
    }
}
