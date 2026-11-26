package com.betwarrior.trainer.application.exception;

import com.betwarrior.trainer.domain.exception.ErrorMessages;
/** The text shown to clients lives in messages.properties under {@link #MESSAGE_KEY}. */
public class ConcurrentUpdateException extends RuntimeException {

    public static final String MESSAGE_KEY = "error.concurrent-update";

    public ConcurrentUpdateException(Throwable cause) {
        super(ErrorMessages.text(MESSAGE_KEY), cause);
    }
}
