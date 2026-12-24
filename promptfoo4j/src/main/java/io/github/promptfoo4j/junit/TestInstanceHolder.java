package io.github.promptfoo4j.junit;

import java.util.function.Supplier;
import org.junit.jupiter.api.extension.TestInstances;

final class TestInstanceHolder {

    // Tests may run in parallel, each with its own instance.
    private final ThreadLocal<TestInstances> current = new ThreadLocal<>();

    <T> T callWith(TestInstances instances, Supplier<T> action) {
        current.set(instances);
        try {
            return action.get();
        } finally {
            current.remove();
        }
    }

    Object find(Class<?> type) {
        return current.get()
                .findInstance(type)
                .orElseThrow(() -> new IllegalStateException("No test instance of " + type.getName()));
    }
}
