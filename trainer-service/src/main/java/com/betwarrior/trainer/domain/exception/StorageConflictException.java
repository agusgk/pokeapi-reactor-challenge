package com.betwarrior.trainer.domain.exception;

public abstract class StorageConflictException extends DomainException {

    protected StorageConflictException(String code, String messageKey, Object... arguments) {
        super(code, messageKey, arguments);
    }
}
