package io.github.promptfoo4j.junit;

import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.EvalCase;
import io.github.promptfoo4j.core.EvalResult;
import io.github.promptfoo4j.core.EvalRunner;
import io.github.promptfoo4j.core.EvalSuite;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestTemplateInvocationContext;
import org.junit.jupiter.api.extension.TestTemplateInvocationContextProvider;
import org.junit.platform.commons.support.AnnotationSupport;

final class PromptfooExtension implements TestTemplateInvocationContextProvider {

    @Override
    public boolean supportsTestTemplate(ExtensionContext context) {
        return findAnnotation(context) != null;
    }

    @Override
    public Stream<TestTemplateInvocationContext> provideTestTemplateInvocationContexts(ExtensionContext context) {
        PromptfooTest annotation = findAnnotation(context);
        boolean declaresResult =
                Arrays.asList(context.getRequiredTestMethod().getParameterTypes()).contains(EvalResult.class);
        if (!annotation.autoAssert() && !declaresResult) {
            throw new ConfigException("@PromptfooTest(autoAssert = false) requires an EvalResult parameter");
        }

        EvalSuite suite = EvalSuite.load(locate(annotation.value(), context.getRequiredTestClass()));
        if (suite.cases().isEmpty()) {
            throw new ConfigException(annotation.value() + " declares no combination to evaluate");
        }
        TestInstanceHolder instances = new TestInstanceHolder();
        EvalRunner runner = EvalRunner.create(
                suite, List.of(new JavaProviderFactory(context.getRequiredTestClass(), instances)));
        ReportWriter report = ReportWriter.register(suite, context);
        return suite.cases().stream()
                .map(evalCase -> invocation(evalCase, runner, instances, annotation.autoAssert(), report));
    }

    private static TestTemplateInvocationContext invocation(
            EvalCase evalCase,
            EvalRunner runner,
            TestInstanceHolder instances,
            boolean autoAssert,
            ReportWriter report) {
        return new PromptfooInvocation(evalCase, runner, instances, autoAssert, report);
    }

    private static PromptfooTest findAnnotation(ExtensionContext context) {
        return AnnotationSupport.findAnnotation(context.getTestMethod(), PromptfooTest.class)
                .orElse(null);
    }

    private static Path locate(String name, Class<?> testClass) {
        URL resource = testClass.getClassLoader().getResource(name);
        if (resource != null && resource.getProtocol().equals("file")) {
            try {
                return Path.of(resource.toURI());
            } catch (URISyntaxException e) {
                throw new ConfigException("Invalid location: " + resource, e);
            }
        }
        Path file = Path.of(name);
        if (!Files.isRegularFile(file)) {
            throw new ConfigException(
                    "Configuration file not found on the classpath or in " + Path.of("").toAbsolutePath() + ": " + name);
        }
        return file;
    }
}
