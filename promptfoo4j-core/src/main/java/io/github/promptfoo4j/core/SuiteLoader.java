package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.System.Logger.Level;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

final class SuiteLoader {

    private static final System.Logger LOG = System.getLogger(EvalSuite.class.getName());
    private static final int MAX_VAR_LENGTH = 40;

    private final Path file;
    private final FileLoader files;

    SuiteLoader(Path file) {
        this.file = file.toAbsolutePath().normalize();
        this.files = new FileLoader(this.file.getParent());
    }

    EvalSuite load() {
        JsonNode config = FileLoader.parseYaml(FileLoader.read(file, "config"), file.toString());
        if (!config.isObject()) {
            throw new ConfigException(file + " must contain a YAML object");
        }
        ConfigSchema.validate(config, file.toString());
        checkRootKeys((ObjectNode) config);

        List<Prompt> prompts = new PromptParser(files).parse(config.get("prompts"));
        List<ProviderSpec> providers = ProviderParser.parse(config.get("providers"));
        TestSpec defaults = parseDefaults(config.get("defaultTest"));
        EvalContext context = new EvalContext(files, new Templates(parseEnv(config.get("env"))));

        List<EvalCase> cases = new ArrayList<>();
        for (LocatedTest located : parseTests(config.get("tests"))) {
            addCases(cases, located.test().withDefaults(defaults), located.path(), prompts, providers, context);
        }
        return new EvalSuite(cases);
    }

    private void checkRootKeys(ObjectNode config) {
        ObjectNode effective = config.deepCopy();
        for (String key : SupportedKeys.ROOT_WITHOUT_EFFECT) {
            if (effective.remove(key) != null) {
                LOG.log(Level.WARNING, "{0}: \"{1}\" has no effect in the Java engine", file, key);
            }
        }
        SupportedKeys.check(effective, "", SupportedKeys.ROOT);
    }

    private TestSpec parseDefaults(JsonNode node) {
        if (AssertionParser.isAbsent(node)) {
            return TestSpec.EMPTY;
        }
        JsonNode defaults = node.isTextual() ? files.readTree(node.textValue(), "defaultTest") : node;
        return TestSpec.parse(defaults, "defaultTest", SupportedKeys.DEFAULT_TEST);
    }

    private static Map<String, String> parseEnv(JsonNode node) {
        Map<String, String> env = new LinkedHashMap<>();
        if (!AssertionParser.isAbsent(node)) {
            node.fields().forEachRemaining(field -> env.put(field.getKey(), Json.text(field.getValue())));
        }
        return env;
    }

    private List<LocatedTest> parseTests(JsonNode node) {
        if (AssertionParser.isAbsent(node)) {
            return List.of(new LocatedTest(TestSpec.EMPTY, "tests"));
        }
        List<LocatedTest> tests = new ArrayList<>();
        collectTests(node, "tests", tests);
        return tests;
    }

    private void collectTests(JsonNode node, String path, List<LocatedTest> tests) {
        if (node.isTextual()) {
            for (String reference : testFiles(node.textValue(), path)) {
                collectTests(files.readTree(reference, path), path + "(" + reference + ")", tests);
            }
        } else if (node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                collectTests(node.get(i), path + "[" + i + "]", tests);
            }
        } else {
            tests.add(new LocatedTest(TestSpec.parse(node, path, SupportedKeys.TEST), path));
        }
    }

    private List<String> testFiles(String reference, String path) {
        if (!FileLoader.isReference(reference)) {
            throw ConfigException.at(path, "use " + FileLoader.PREFIX + reference + " to load test cases from a file");
        }
        List<String> references = files.expand(reference, path);
        for (String found : references) {
            if (!List.of("yaml", "yml", "json").contains(FileLoader.extension(found))) {
                throw ConfigException.unsupported(path, found);
            }
        }
        return references;
    }

    private void addCases(
            List<EvalCase> cases,
            TestSpec test,
            String path,
            List<Prompt> prompts,
            List<ProviderSpec> providers,
            EvalContext context) {
        List<Map<String, Object>> combinations = Boolean.TRUE.equals(test.disableVarExpansion())
                ? List.of(test.vars())
                : new VarExpander(files).expand(test.vars(), path + ".vars");
        for (int repetition = 1; repetition <= test.repetitions(); repetition++) {
            for (Map<String, Object> vars : combinations) {
                vars.forEach((name, value) -> VarFiles.check(value, path + ".vars." + name));
                String name = describe(test, vars, combinations.size() > 1);
                for (ProviderSpec provider : providers) {
                    if (!NameFilter.matches(test.providers(), provider.id(), provider.label())) {
                        continue;
                    }
                    for (Prompt prompt : prompts) {
                        if (NameFilter.matches(test.prompts(), prompt.id(), prompt.label())) {
                            cases.add(new EvalCase(
                                    displayName(name, prompt, provider, repetition, test.repetitions()),
                                    prompt,
                                    provider,
                                    vars,
                                    test.assertions(),
                                    test.threshold(),
                                    test.providerOutput(),
                                    context));
                        }
                    }
                }
            }
        }
    }

    private static String displayName(
            String name, Prompt prompt, ProviderSpec provider, int repetition, int repetitions) {
        String text = (name.isEmpty() ? "" : name + " · ") + shorten(prompt.label()) + " · " + provider.displayName();
        return repetitions == 1 ? text : text + " · #" + repetition;
    }

    private static String describe(TestSpec test, Map<String, Object> vars, boolean expanded) {
        String values = vars.entrySet().stream()
                .map(var -> var.getKey() + "=" + shorten(Json.text(Json.MAPPER.valueToTree(var.getValue()))))
                .collect(Collectors.joining(", "));
        if (test.description() == null) {
            return values;
        }
        return expanded ? test.description() + " [" + values + "]" : test.description();
    }

    private static String shorten(String text) {
        String line = text.strip().replaceAll("\\s+", " ");
        return line.length() <= MAX_VAR_LENGTH ? line : line.substring(0, MAX_VAR_LENGTH - 1) + "…";
    }

    private record LocatedTest(TestSpec test, String path) {}
}
