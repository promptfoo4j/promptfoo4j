package io.github.promptfoo4j.core;

import com.hubspot.jinjava.Jinjava;
import com.hubspot.jinjava.JinjavaConfig;
import com.hubspot.jinjava.el.ext.ExtendedParser;
import com.hubspot.jinjava.interpret.Context;
import com.hubspot.jinjava.interpret.RenderResult;
import com.hubspot.jinjava.interpret.TemplateError;
import java.util.Map;

final class JinjavaEngine implements TemplateEngine {

    private static final String FILTER_PREFIX = ExtendedParser.FILTER_PREFIX;

    // Nested interpretation would execute template syntax found in LLM or user-provided values.
    private final Jinjava jinjava =
            new Jinjava(JinjavaConfig.newBuilder().withNestedInterpretationEnabled(false).build());

    JinjavaEngine() {
        jinjava.getGlobalContext().registerFilter(new DumpFilter());
    }

    @Override
    public String render(String template, Map<String, Object> vars) {
        RenderResult result = jinjava.renderForResult(template, vars);
        checkFilters(result.getContext());
        if (!result.getErrors().isEmpty()) {
            TemplateError error = result.getErrors().get(0);
            throw new IllegalArgumentException(error.getMessage(), error.getException());
        }
        return result.getOutput();
    }

    // Jinjava renders the result of an unknown filter as an empty text, without an error.
    private static void checkFilters(Context context) {
        for (String value : context.getResolvedValues()) {
            if (value.startsWith(FILTER_PREFIX)) {
                String name = value.substring(FILTER_PREFIX.length());
                if (context.getFilter(name) == null) {
                    throw new IllegalArgumentException("unknown filter \"" + name + "\"");
                }
            }
        }
    }
}
