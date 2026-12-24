package io.github.promptfoo4j.core;

import java.util.function.Supplier;

/**
 * Creates providers from objects of the types it supports, such as the client of a model. Discovered with
 * {@link java.util.ServiceLoader}.
 *
 * <p>The JUnit integration uses it for the fields annotated with {@code @PromptfooProvider}. Experimental: it may
 * change in any version.
 */
public interface ProviderAdapter {

    /** Whether this adapter supports objects declared with this type. */
    boolean supports(Class<?> type);

    /**
     * Creates the provider. Runs while the tests are listed, before the object exists, so it must not read
     * {@code target} or call any external service.
     *
     * @param type declared type of the object
     * @param target gives the object of the current test, which is never {@code null}. Read it in each call of the
     *     provider and in the same thread, because each test may have its own object
     * @param spec declaration that uses the object, with its options
     * @throws ConfigException if the type or the declared options are invalid or not supported
     */
    Provider create(Class<?> type, Supplier<?> target, ProviderSpec spec);
}
