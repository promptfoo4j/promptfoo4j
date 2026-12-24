package io.github.promptfoo4j.core;

/** An evaluation could not be completed, as opposed to completing with failed assertions. */
public final class EvalExecutionException extends RuntimeException {

    public EvalExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
