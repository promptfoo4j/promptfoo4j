package io.github.promptfoo4j.core;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

final class Suites {

    private Suites() {}

    static Path write(Path dir, String name, String content) {
        try {
            Path file = dir.resolve(name);
            Files.createDirectories(file.getParent());
            return Files.writeString(file, content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static EvalSuite load(Path dir, String yaml) {
        return EvalSuite.load(write(dir, "promptfooconfig.yaml", yaml));
    }

    static List<EvalResult> run(Path dir, String yaml, ProviderFactory... factories) {
        EvalSuite suite = load(dir, yaml);
        EvalRunner runner = EvalRunner.create(suite, List.of(factories));
        return suite.cases().stream().map(runner::run).toList();
    }
}
