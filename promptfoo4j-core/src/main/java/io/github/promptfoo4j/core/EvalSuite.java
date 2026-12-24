package io.github.promptfoo4j.core;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** All combinations declared by a promptfoo configuration file. Immutable. */
public final class EvalSuite {

    private final List<EvalCase> cases;

    EvalSuite(List<EvalCase> cases) {
        this.cases = List.copyOf(cases);
    }

    /**
     * Reads a configuration file and expands its combinations, without calling any provider.
     *
     * @throws ConfigException if the file is invalid or uses an unsupported feature
     */
    public static EvalSuite load(Path file) {
        return new SuiteLoader(Objects.requireNonNull(file, "file")).load();
    }

    /** Combinations of test case, repetition, provider and prompt, in promptfoo's order. */
    public List<EvalCase> cases() {
        return cases;
    }
}
