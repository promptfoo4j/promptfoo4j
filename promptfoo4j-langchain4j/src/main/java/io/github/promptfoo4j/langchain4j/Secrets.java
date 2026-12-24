package io.github.promptfoo4j.langchain4j;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

// A server can repeat the key in an error.
final class Secrets {

    private static final int MIN_LENGTH = 6;
    private static final String MASK = "***";

    private final List<String> values;

    Secrets(Collection<String> values) {
        this.values = values.stream()
                .filter(Objects::nonNull)
                .filter(value -> value.length() >= MIN_LENGTH)
                .toList();
    }

    RuntimeException clean(RuntimeException error) {
        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));
        if (values.stream().noneMatch(trace.toString()::contains)) {
            return error;
        }
        String message = String.valueOf(error.getMessage());
        for (String value : values) {
            message = message.replace(value, MASK);
        }
        RuntimeException clean = new IllegalStateException(message);
        clean.setStackTrace(error.getStackTrace());
        return clean;
    }

    @Override
    public String toString() {
        return "Secrets[" + values.size() + "]";
    }
}
