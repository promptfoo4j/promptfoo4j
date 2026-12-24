package io.github.promptfoo4j.langchain4j;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MissingDependencyTest {

    private static final List<String> VENDORS =
            List.of("langchain4j-open-ai", "langchain4j-anthropic", "langchain4j-ollama");

    @TempDir
    Path dir;

    @ParameterizedTest
    @CsvSource({
            "openai:chat:m, langchain4j-open-ai",
            "openai:responses:m, langchain4j-open-ai",
            "anthropic:messages:m, langchain4j-anthropic",
            "ollama:chat:m, langchain4j-ollama"
    })
    void namesTheDependencyToAdd(String provider, String artifact) throws Exception {
        assertThat(create(provider, artifact))
                .startsWith("io.github.promptfoo4j.core.ConfigException: providers[0]: ")
                .contains("dev.langchain4j:" + artifact);

        for (String other : VENDORS) {
            if (!other.equals(artifact)) {
                assertThat(create(provider, other)).isNull();
            }
        }
    }

    private String create(String provider, String missingArtifact) throws Exception {
        Path file = Files.writeString(
                dir.resolve("promptfooconfig.yaml"), "prompts: [hi]\nproviders: ['" + provider + "']");
        URL[] classPath = Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
                .filter(entry -> !entry.contains(missingArtifact))
                .map(MissingDependencyTest::toUrl)
                .toArray(URL[]::new);
        Thread thread = Thread.currentThread();
        ClassLoader original = thread.getContextClassLoader();
        try (URLClassLoader loader = new URLClassLoader(classPath, ClassLoader.getPlatformClassLoader())) {
            thread.setContextClassLoader(loader);
            Class<?> suiteType = loader.loadClass("io.github.promptfoo4j.core.EvalSuite");
            Object suite = suiteType.getMethod("load", Path.class).invoke(null, file);
            loader.loadClass("io.github.promptfoo4j.core.EvalRunner")
                    .getMethod("create", suiteType, List.class)
                    .invoke(null, suite, List.of());
            return null;
        } catch (InvocationTargetException e) {
            return e.getCause().toString();
        } finally {
            thread.setContextClassLoader(original);
        }
    }

    private static URL toUrl(String entry) {
        try {
            return Path.of(entry).toUri().toURL();
        } catch (java.net.MalformedURLException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
