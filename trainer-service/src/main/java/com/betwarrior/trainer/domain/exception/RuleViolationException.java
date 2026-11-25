package com.betwarrior.trainer.domain.exception;

public class RuleViolationException extends DomainException {

    public RuleViolationException(String code, String message) {
        super(code, message);
    }
}
