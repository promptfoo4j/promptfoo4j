package io.github.promptfoo4j.junit;

import io.github.promptfoo4j.core.EvalCase;
import io.github.promptfoo4j.core.EvalResult;
import io.github.promptfoo4j.core.EvalRunner;
import java.util.List;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.Extension;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.jupiter.api.extension.TestTemplateInvocationContext;

final class PromptfooInvocation
        implements TestTemplateInvocationContext, ParameterResolver, AfterTestExecutionCallback {

    private final EvalCase evalCase;
    private final EvalRunner runner;
    private final TestInstanceHolder instances;
    private final boolean autoAssert;
    private EvalResult result;

    PromptfooInvocation(EvalCase evalCase, EvalRunner runner, TestInstanceHolder instances, boolean autoAssert) {
        this.evalCase = evalCase;
        this.runner = runner;
        this.instances = instances;
        this.autoAssert = autoAssert;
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
        return evaluate(context);
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        if (context.getExecutionException().isPresent()) {
            return;
        }
        EvalResult evaluated = evaluate(context);
        if (autoAssert || evaluated.hasError()) {
            evaluated.assertPassed();
        }
    }

    private EvalResult evaluate(ExtensionContext context) {
        if (result == null) {
            result = instances.callWith(context.getRequiredTestInstances(), () -> runner.run(evalCase));
        }
        return result;
    }
}
