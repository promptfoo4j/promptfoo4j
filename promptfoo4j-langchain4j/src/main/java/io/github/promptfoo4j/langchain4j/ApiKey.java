package io.github.promptfoo4j.langchain4j;

import io.github.promptfoo4j.core.ProviderSpec;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ApiKey {

    private static final Pattern UNRESOLVED = Pattern.compile("\\{\\{\\s*env[.\\[]['\"]?([^\\s'\"}\\]|]+).*");

    private final String value;
    private final String variable;
    private final String path;

    private ApiKey(String value, String variable, String path) {
        this.value = value;
        this.variable = variable;
        this.path = path;
    }

    static ApiKey find(String declared, String variable, ProviderSpec spec) {
        if (declared == null || declared.isBlank()) {
            return new ApiKey(spec.env(variable).orElse(""), variable, spec.path());
        }
        Matcher unresolved = UNRESOLVED.matcher(declared);
        return unresolved.matches()
                ? new ApiKey("", unresolved.group(1), spec.path())
                : new ApiKey(declared, variable, spec.path());
    }

    String orNull() {
        return value.isBlank() ? null : value;
    }

    String require() {
        if (value.isBlank()) {
            throw new IllegalStateException("the API key is not set; set the environment variable " + variable
                    + ", or \"apiKey\" in " + path + ".config");
        }
        return value;
    }

    @Override
    public String toString() {
        return "ApiKey[" + variable + "]";
    }
}
