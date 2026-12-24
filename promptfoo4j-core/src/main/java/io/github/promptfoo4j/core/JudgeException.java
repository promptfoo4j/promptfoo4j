package io.github.promptfoo4j.core;

final class JudgeException extends Exception {

    JudgeException(ProviderSpec judge, String message, Throwable cause) {
        super("judge \"" + judge.id() + "\" of \"llm-rubric\": " + message, cause);
    }
}
