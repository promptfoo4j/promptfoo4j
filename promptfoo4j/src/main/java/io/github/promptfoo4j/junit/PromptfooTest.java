package io.github.promptfoo4j.junit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Runs a promptfoo configuration file, with one test for each combination of prompt, provider, test case and
 * repetition.
 *
 * <p>The method may declare an {@link io.github.promptfoo4j.core.EvalResult} parameter to make additional checks.
 */
@Documented
@Target({ElementType.METHOD, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@TestTemplate
@ExtendWith(PromptfooExtension.class)
public @interface PromptfooTest {

    /** Configuration file, looked up on the classpath and then in the working directory. */
    String value() default "promptfooconfig.yaml";

    /**
     * Whether the test fails when the assertions declared in the file fail. Evaluations that cannot be completed
     * always fail the test.
     */
    boolean autoAssert() default true;
}
