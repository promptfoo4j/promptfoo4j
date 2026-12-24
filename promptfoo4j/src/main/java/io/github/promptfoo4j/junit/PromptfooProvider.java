package io.github.promptfoo4j.junit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Makes a method or a field of the test class available to the configuration file as the provider {@code java:<name>}.
 *
 * <p>A method may take the rendered prompt as a {@code String}, and the variables as a record, whose components have
 * the names of the variables, or as a {@code Map<String, Object>}. It returns a {@code String} or a
 * {@link io.github.promptfoo4j.core.ProviderResponse}.
 *
 * <p>A field may be a {@link io.github.promptfoo4j.core.Provider}, or any type that a
 * {@link io.github.promptfoo4j.core.ProviderAdapter} supports. It is read when the provider is called, after
 * dependency injection and the {@code @BeforeEach} methods.
 */
@Documented
@Target({ElementType.METHOD, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface PromptfooProvider {

    String value();
}
