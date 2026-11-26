package com.betwarrior.trainer.application.exception;

public class ConcurrentUpdateException extends RuntimeException {

    public ConcurrentUpdateException(Throwable cause) {
        super("The trainer storage was modified concurrently, please retry", cause);
    }
}
