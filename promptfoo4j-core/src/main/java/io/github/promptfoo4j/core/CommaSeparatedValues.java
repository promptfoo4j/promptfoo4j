package io.github.promptfoo4j.core;

import java.util.ArrayList;
import java.util.List;

final class CommaSeparatedValues {

    private final String text;
    private int position;

    private CommaSeparatedValues(String text) {
        this.text = text;
    }

    static List<String> parse(String text) {
        return new CommaSeparatedValues(text).parse();
    }

    private List<String> parse() {
        List<String> values = new ArrayList<>();
        skipSeparators();
        while (position < text.length()) {
            values.add(text.charAt(position) == '"' ? readQuoted() : readUnquoted());
            skipSeparators();
        }
        return values;
    }

    private void skipSeparators() {
        while (position < text.length()
                && (text.charAt(position) == ',' || Character.isWhitespace(text.charAt(position)))) {
            position++;
        }
    }

    private String readUnquoted() {
        int comma = text.indexOf(',', position);
        int end = comma < 0 ? text.length() : comma;
        String value = text.substring(position, end).strip();
        position = end;
        return value;
    }

    private String readQuoted() {
        StringBuilder value = new StringBuilder();
        position++;
        while (position < text.length()) {
            char current = text.charAt(position);
            char next = position + 1 < text.length() ? text.charAt(position + 1) : 0;
            if (current == '\\' && (next == '"' || next == '\\') || current == '"' && next == '"') {
                value.append(next);
                position += 2;
            } else if (current == '"') {
                position++;
                requireSeparator();
                return value.toString();
            } else {
                value.append(current);
                position++;
            }
        }
        throw new IllegalArgumentException("Unterminated quoted value in: " + text);
    }

    private void requireSeparator() {
        String rest = text.substring(position).stripLeading();
        if (!rest.isEmpty() && rest.charAt(0) != ',') {
            throw new IllegalArgumentException("Expected a comma after a quoted value in: " + text);
        }
    }
}
