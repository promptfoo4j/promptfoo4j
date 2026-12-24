package io.github.promptfoo4j.core;

/** Creates providers for the identifiers it supports. Discovered with {@link java.util.ServiceLoader}. */
public interface ProviderFactory {

    boolean supports(ProviderSpec spec);

    /**
     * Creates the provider. Must not call any external service.
     *
     * @throws ConfigException if the declared options are invalid or not supported
     */
    Provider create(ProviderSpec spec);
}
