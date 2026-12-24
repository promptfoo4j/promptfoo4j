package io.github.promptfoo4j.core;

import java.util.Map;

/**
 * Input to a provider.
 *
 * @param prompt rendered prompt
 * @param vars   variables of the test case, after rendering
 */
public record ProviderRequest(String prompt, Map<String, Object> vars) {}
