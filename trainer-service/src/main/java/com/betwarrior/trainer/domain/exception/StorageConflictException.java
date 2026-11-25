package com.betwarrior.trainer.domain.exception;

public abstract class StorageConflictException extends DomainException {

    protected StorageConflictException(String code, String message) {
        super(code, message);
    }
}
