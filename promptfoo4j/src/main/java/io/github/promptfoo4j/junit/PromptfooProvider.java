package io.github.promptfoo4j.junit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Makes a method of the test class available to the configuration file as the provider {@code java:<name>}.
 *
 * <p>The method may take the rendered prompt as a {@code String} and the variables as a
 * {@code Map<String, Object>}, and returns a {@code String} or a
 * {@link io.github.promptfoo4j.core.ProviderResponse}.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface PromptfooProvider {

    String value();
}
