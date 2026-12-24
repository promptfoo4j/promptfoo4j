package io.github.promptfoo4j.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

final class CaseExpander {

    private static final int MAX_TEXT_LENGTH = 40;

    private final List<Prompt> prompts;
    private final List<ProviderSpec> providers;
    private final EvalContext context;

    CaseExpander(List<Prompt> prompts, List<ProviderSpec> providers, EvalContext context) {
        this.prompts = prompts;
        this.providers = providers;
        this.context = context;
    }

    List<EvalCase> expand(TestSpec test, String path) {
        List<Map<String, Object>> combinations = test.options().expandsVars()
                ? new VarExpander(context.files()).expand(test.vars(), path + ".vars")
                : List.of(test.vars());
        combinations.forEach(vars -> checkFiles(vars, path + ".vars"));

        List<EvalCase> cases = new ArrayList<>();
        int repetitions = test.options().repetitions();
        for (int repetition = 1; repetition <= repetitions; repetition++) {
            String suffix = repetitions == 1 ? "" : " · #" + repetition;
            for (Map<String, Object> vars : combinations) {
                cases.addAll(combine(test, vars, describe(test, vars, combinations.size() > 1), suffix));
            }
        }
        return cases;
    }

    private List<EvalCase> combine(TestSpec test, Map<String, Object> vars, String prefix, String suffix) {
        return providers.stream()
                .filter(test.filter()::accepts)
                .flatMap(provider -> prompts.stream().filter(test.filter()::accepts).map(prompt -> {
                    String name = prefix + shorten(prompt.label()) + " · " + provider.displayName() + suffix;
                    return new EvalCase(name, prompt, provider, vars, test, context);
                }))
                .toList();
    }

    private static void checkFiles(Map<String, Object> vars, String path) {
        vars.forEach((name, value) -> VarFiles.check(value, path + "." + name));
    }

    private static String describe(TestSpec test, Map<String, Object> vars, boolean expanded) {
        String values = vars.entrySet().stream()
                .map(var -> var.getKey() + "=" + shorten(Json.text(Json.MAPPER.valueToTree(var.getValue()))))
                .collect(Collectors.joining(", "));
        if (test.description() == null) {
            return values.isEmpty() ? "" : values + " · ";
        }
        return test.description() + (expanded ? " [" + values + "]" : "") + " · ";
    }

    private static String shorten(String text) {
        String line = text.strip().replaceAll("\\s+", " ");
        return line.length() <= MAX_TEXT_LENGTH ? line : line.substring(0, MAX_TEXT_LENGTH - 1) + "…";
    }
}
