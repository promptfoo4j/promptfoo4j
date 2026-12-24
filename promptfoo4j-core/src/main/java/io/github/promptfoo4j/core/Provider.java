package io.github.promptfoo4j.core;

/**
 * Produces an output for a prompt, usually by calling a model or application code.
 *
 * <p>Implementations must be safe for concurrent calls, because tests may run in parallel.
 */
@FunctionalInterface
public interface Provider {

    ProviderResponse call(ProviderRequest request) throws Exception;
}
