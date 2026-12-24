package io.github.promptfoo4j.core;

/** Produces an output for a prompt, usually by calling a model or application code. */
@FunctionalInterface
public interface Provider {

    ProviderResponse call(ProviderRequest request) throws Exception;
}
