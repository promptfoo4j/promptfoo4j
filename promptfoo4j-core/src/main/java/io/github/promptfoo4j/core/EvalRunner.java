package io.github.promptfoo4j.core;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

/** Runs the cases of an {@link EvalSuite}. */
public final class EvalRunner {

    private final Map<ProviderSpec, Provider> providers;

    private EvalRunner(Map<ProviderSpec, Provider> providers) {
        this.providers = providers;
    }

    /**
     * Creates a runner for a suite, without calling any provider.
     *
     * @param factories factories that take precedence over those found with {@link ServiceLoader}
     * @throws ConfigException if no factory supports one of the declared providers
     */
    public static EvalRunner create(EvalSuite suite, List<ProviderFactory> factories) {
        List<ProviderFactory> available = new ArrayList<>(factories);
        available.add(new EchoProviderFactory());
        ServiceLoader.load(ProviderFactory.class).forEach(available::add);

        Map<ProviderSpec, Provider> providers = new HashMap<>();
        for (EvalCase evalCase : suite.cases()) {
            providers.computeIfAbsent(evalCase.provider(), spec -> createProvider(spec, available));
        }
        return new EvalRunner(providers);
    }

    private static Provider createProvider(ProviderSpec spec, List<ProviderFactory> factories) {
        return factories.stream()
                .filter(factory -> factory.supports(spec))
                .findFirst()
                .orElseThrow(() -> new ConfigException("No provider found for \"" + spec.id() + "\""))
                .create(spec);
    }

    /** Calls the provider and checks the assertions. Failures are reported in the result. */
    public EvalResult run(EvalCase evalCase) {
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
        return EvalResult.failed(evalCase, new EvalExecutionException(message, cause));
    }

    private EvalResult execute(EvalCase evalCase) throws Exception {
        EvalContext context = evalCase.context();
        Map<String, Object> vars =
                context.templates().resolveReferences(VarFiles.load(evalCase.vars(), context.files()));
        String prompt = context.templates().renderPrompt(evalCase.prompt().raw(), vars);

        long start = System.nanoTime();
        ProviderResponse response = evalCase.providerOutput() != null
                ? ProviderResponse.of(evalCase.providerOutput())
                : providers.get(evalCase.provider()).call(new ProviderRequest(prompt, vars));
        Duration latency = Duration.ofNanos(System.nanoTime() - start);
        if (response == null) {
            throw new IllegalStateException("provider \"" + evalCase.provider().id() + "\" returned null");
        }

        AssertionEvaluator evaluator = new AssertionEvaluator(
                context, vars, response.output(), latency.toNanos() / 1e6, response.cost());
        List<AssertionResult> assertions = evaluator.evaluateAll(evalCase.assertions());
        Score score = assertions.isEmpty()
                ? new Score(true, 1, "No assertions")
                : Score.of(assertions, evalCase.threshold());
        return EvalResult.completed(evalCase, prompt, response, latency, assertions, score);
    }
}
