package com.betwarrior.trainer.application.exception;

public class CatalogUnavailableException extends RuntimeException {

    public CatalogUnavailableException(Throwable cause) {
        super("The pokemon catalog is not available", cause);
    }
}
