package io.github.promptfoo4j.core;

import java.util.Map;

/**
 * Renders the templates of a configuration file. Discovered with {@link java.util.ServiceLoader}, and used instead of
 * the default engine. Having more than one is an error. Experimental: it may change in any version.
 *
 * <p>Implementations must follow the syntax of Nunjucks, as promptfoo does, and be safe for concurrent calls. The text
 * is not escaped for HTML, a variable that does not exist becomes an empty text, and template syntax in the value of
 * a variable is not executed.
 */
public interface TemplateEngine {

    /**
     * Renders a template.
     *
     * @param vars variables by name, with the environment variables in {@code env}
     * @throws RuntimeException if the template is invalid, or uses a filter that does not exist
     */
    String render(String template, Map<String, Object> vars);
}
