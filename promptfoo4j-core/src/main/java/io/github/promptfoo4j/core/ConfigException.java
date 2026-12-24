package io.github.promptfoo4j.core;

/** The configuration is invalid or uses a feature that the Java engine does not support. */
public final class ConfigException extends RuntimeException {

    public ConfigException(String message) {
        super(message);
    }

    public ConfigException(String message, Throwable cause) {
        super(message, cause);
    }

    static ConfigException at(String path, String message) {
        return new ConfigException(path + ": " + message);
    }

    static ConfigException unsupported(String path, String feature) {
        return at(path, "\"" + feature + "\" is not supported by the Java engine");
    }
}
