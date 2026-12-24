package io.github.promptfoo4j.core;

import com.hubspot.jinjava.interpret.JinjavaInterpreter;
import com.hubspot.jinjava.lib.filter.Filter;
import java.util.Map;

final class DumpFilter implements Filter {

    private static final int MAX_INDENT = 10;

    @Override
    public String getName() {
        return "dump";
    }

    @Override
    public Object filter(Object value, JinjavaInterpreter interpreter, Object[] args, Map<String, Object> kwargs) {
        return Json.stringify(Json.MAPPER.valueToTree(value), args.length == 0 ? "" : indent(args[0]));
    }

    @Override
    public Object filter(Object value, JinjavaInterpreter interpreter, String... args) {
        return filter(value, interpreter, args, Map.of());
    }

    private static String indent(Object argument) {
        if (argument instanceof Number number) {
            return " ".repeat(Math.max(0, Math.min(MAX_INDENT, number.intValue())));
        }
        if (argument instanceof CharSequence text) {
            return text.toString().substring(0, Math.min(MAX_INDENT, text.length()));
        }
        return "";
    }
}
