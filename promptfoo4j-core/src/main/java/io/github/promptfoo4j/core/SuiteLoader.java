package io.github.promptfoo4j.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.System.Logger.Level;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class SuiteLoader {

    private static final System.Logger LOG = System.getLogger(EvalSuite.class.getName());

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
        EvalContext context = new EvalContext(files, new Templates(parseEnv(config.get("env"))));
        List<ProviderSpec> providers = ProviderParser.parse(config.get("providers")).stream()
                .map(provider -> provider.resolve(context.templates()))
                .toList();
        TestSpec defaults = parseDefaults(config.get("defaultTest")).resolveGrading(providers, context);
        defaults.filter().check(prompts, providers, "defaultTest");

        CaseExpander expander = new CaseExpander(prompts, providers, context);
        List<EvalCase> cases = new ArrayList<>();
        for (LocatedTest located : parseTests(config.get("tests"))) {
            located.test().filter().check(prompts, providers, located.path());
            TestSpec test = located.test().resolveGrading(providers, context).withDefaults(defaults);
            cases.addAll(expander.expand(test, located.path()));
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
        if (Nodes.isAbsent(node)) {
            return TestSpec.empty();
        }
        JsonNode defaults = node.isTextual() ? files.readTree(node.textValue(), "defaultTest") : node;
        return TestSpec.parse(defaults, "defaultTest", SupportedKeys.DEFAULT_TEST);
    }

    private static Map<String, String> parseEnv(JsonNode node) {
        Map<String, String> env = new LinkedHashMap<>();
        if (!Nodes.isAbsent(node)) {
            node.fields().forEachRemaining(field -> env.put(field.getKey(), Json.text(field.getValue())));
        }
        return env;
    }

    private List<LocatedTest> parseTests(JsonNode node) {
        if (Nodes.isAbsent(node)) {
            return List.of(new LocatedTest(TestSpec.empty(), "tests"));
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

    private record LocatedTest(TestSpec test, String path) {}
}
