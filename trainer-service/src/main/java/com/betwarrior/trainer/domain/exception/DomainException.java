package com.betwarrior.trainer.domain.exception;

import java.util.Arrays;

/**
 * A broken business rule. The text shown to clients lives in messages.properties under {@link #messageKey()}, so the
 * domain only says what went wrong and with which values.
 */
public abstract class DomainException extends RuntimeException {

    private final String code;
    private final String messageKey;
    private final transient Object[] arguments;

    protected DomainException(String code, String messageKey, Object... arguments) {
        super(messageKey + " " + Arrays.toString(arguments));
        this.code = code;
        this.messageKey = messageKey;
        this.arguments = arguments.clone();
    }

    public String code() {
        return code;
    }

    public String messageKey() {
        return messageKey;
    }

    public Object[] arguments() {
        return arguments.clone();
    }
}
