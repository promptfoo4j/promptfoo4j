package io.github.promptfoo4j.junit;

import io.github.promptfoo4j.core.EvalReport;
import io.github.promptfoo4j.core.EvalResult;
import io.github.promptfoo4j.core.EvalSuite;
import java.io.IOException;
import java.lang.System.Logger.Level;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.junit.jupiter.api.extension.ExtensionContext.Store.CloseableResource;

// JUnit closes it when all the combinations of the method have finished.
@SuppressWarnings("deprecation") // The replacement, AutoCloseable, is only closed since JUnit 5.13.
final class ReportWriter implements CloseableResource {

    private static final System.Logger LOG = System.getLogger(ReportWriter.class.getName());

    private final String name;
    private final EvalSuite suite;
    private final Path directory;
    private final Queue<EvalResult> results = new ConcurrentLinkedQueue<>();

    private ReportWriter(String name, EvalSuite suite, Path directory) {
        this.name = name;
        this.suite = suite;
        this.directory = directory;
    }

    static ReportWriter register(EvalSuite suite, ExtensionContext context) {
        Class<?> testClass = context.getRequiredTestClass();
        String name = testClass.getName().replace('$', '.') + "-"
                + context.getRequiredTestMethod().getName();
        ReportWriter writer = new ReportWriter(name, suite, buildDirectory(testClass).resolve("promptfoo4j"));
        context.getStore(Namespace.create(ReportWriter.class)).put(name, writer);
        return writer;
    }

    void add(EvalResult result) {
        results.add(result);
    }

    // A report that cannot be written must not change the outcome of the tests.
    @Override
    public void close() {
        if (results.isEmpty()) {
            return;
        }
        try {
            Path file = EvalReport.of(name, suite, results).writeTo(directory);
            LOG.log(Level.INFO, "Report: {0}", file.toUri());
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.WARNING, "Could not write the report of " + name, e);
        }
    }

    private static Path buildDirectory(Class<?> testClass) {
        CodeSource source = testClass.getProtectionDomain().getCodeSource();
        if (source != null && source.getLocation() != null) {
            for (Path path = toPath(source); path != null; path = path.getParent()) {
                if (path.endsWith("target") || path.endsWith("build")) {
                    return path;
                }
            }
        }
        return Path.of(isGradle() ? "build" : "target");
    }

    private static Path toPath(CodeSource source) {
        try {
            URI location = source.getLocation().toURI();
            return location.getScheme().equals("file") ? Path.of(location) : null;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private static boolean isGradle() {
        return Files.exists(Path.of("build.gradle")) || Files.exists(Path.of("build.gradle.kts"));
    }
}
