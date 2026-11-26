package com.betwarrior.trainer.domain.exception;

/** Data that can never be valid, such as a corrupt catalog entry. A bug or a broken source, never a client error. */
public class InvariantViolationException extends RuntimeException {

    public InvariantViolationException(String messageKey, Object... arguments) {
        super(ErrorMessages.text(messageKey, arguments));
    }
}
