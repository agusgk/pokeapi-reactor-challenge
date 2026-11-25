package com.betwarrior.trainer.application.port.out;

public class ConcurrentUpdateException extends RuntimeException {

    public ConcurrentUpdateException(Throwable cause) {
        super("The trainer storage was modified concurrently, please retry", cause);
    }
}
