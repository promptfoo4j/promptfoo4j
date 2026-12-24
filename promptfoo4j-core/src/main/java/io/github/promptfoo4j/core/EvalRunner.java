package io.github.promptfoo4j.core;

import java.time.Duration;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ServiceLoader;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Runs the cases of an {@link EvalSuite}.
 *
 * <p>Safe for concurrent use, as long as the providers are.
 */
public final class EvalRunner {

    private final Map<EvalCase, Provider> providers;
    private final Map<ProviderSpec, Provider> judges;

    private EvalRunner(Map<EvalCase, Provider> providers, Map<ProviderSpec, Provider> judges) {
        this.providers = providers;
        this.judges = judges;
    }

    /**
     * Creates a runner for a suite, without calling any provider.
     *
     * @param factories factories that take precedence over those found with {@link ServiceLoader}
     * @throws ConfigException if no factory supports one of the declared providers
     */
    public static EvalRunner create(EvalSuite suite, List<ProviderFactory> factories) {
        Objects.requireNonNull(suite, "suite");
        List<ProviderFactory> available = new ArrayList<>(factories);
        available.add(new EchoProviderFactory());
        ServiceLoader.load(ProviderFactory.class).forEach(available::add);

        Map<ProviderSpec, Provider> created = new IdentityHashMap<>();
        Function<ProviderSpec, Provider> create =
                declared -> created.computeIfAbsent(declared, spec -> createProvider(spec, available));
        Map<EvalCase, Provider> providers = new IdentityHashMap<>();
        for (EvalCase evalCase : suite.cases()) {
            providers.put(evalCase, create.apply(evalCase.provider()));
            evalCase.test().assertions().stream()
                    .flatMap(EvalRunner::judges)
                    .forEach(create::apply);
        }
        return new EvalRunner(providers, created);
    }

    private static Stream<ProviderSpec> judges(AssertionSpec assertion) {
        return assertion.grading() != null
                ? Stream.of(assertion.grading().judge().spec())
                : assertion.children().stream().flatMap(EvalRunner::judges);
    }

    private static Provider createProvider(ProviderSpec spec, List<ProviderFactory> factories) {
        Provider provider = factories.stream()
                .filter(factory -> factory.supports(spec))
                .findFirst()
                .orElseThrow(() -> ConfigException.at(spec.path(), "no provider found for \"" + spec.id() + "\""))
                .create(spec);
        return Objects.requireNonNull(provider, () -> "The factory returned null for " + spec.id());
    }

    /**
     * Calls the provider and checks the assertions. Failures are reported in the result.
     *
     * @throws IllegalArgumentException if the case does not belong to the suite of this runner
     */
    public EvalResult run(EvalCase evalCase) {
        Objects.requireNonNull(evalCase, "evalCase");
        if (!providers.containsKey(evalCase)) {
            throw new IllegalArgumentException("\"" + evalCase + "\" does not belong to the suite of this runner");
        }
        try {
            return execute(evalCase);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return failed(evalCase, e);
        } catch (Exception e) {
            return failed(evalCase, e);
        }
    }

    private static EvalResult failed(EvalCase evalCase, Exception cause) {
        String message = "Could not evaluate \"" + evalCase.displayName() + "\": " + cause.getMessage();
        Throwable origin = cause instanceof JudgeException && cause.getCause() != null ? cause.getCause() : cause;
        return EvalResult.failed(evalCase, new EvalExecutionException(message, origin));
    }

    private EvalResult execute(EvalCase evalCase) throws Exception {
        EvalContext context = evalCase.context();
        Map<String, Object> vars =
                context.templates().resolveReferences(VarFiles.load(evalCase.vars(), context.files()));
        String prompt = context.templates().renderPrompt(evalCase.prompt().raw(), vars);

        long start = System.nanoTime();
        ProviderResponse response = evalCase.test().providerOutput() != null
                ? ProviderResponse.of(evalCase.test().providerOutput())
                : providers.get(evalCase).call(ProviderRequest.of(prompt, vars));
        Duration latency = Duration.ofNanos(System.nanoTime() - start);
        if (response == null) {
            throw new IllegalStateException("provider \"" + evalCase.provider().id() + "\" returned null");
        }

        AssertionEvaluator evaluator = new AssertionEvaluator(
                context,
                vars,
                response.output(),
                latency.toNanos() / 1e6,
                response.cost(),
                new RubricGrader(context.templates(), judges));
        List<AssertionResult> assertions = evaluator.evaluateAll(evalCase.test().assertions());
        Score score = assertions.isEmpty()
                ? new Score(true, 1, "No assertions")
                : Score.of(assertions, evalCase.test().threshold());
        return EvalResult.completed(evalCase, prompt, response, latency, assertions, score);
    }
}
