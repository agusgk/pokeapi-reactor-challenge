package com.betwarrior.trainer.domain.exception;

public class RuleViolationException extends DomainException {

    public RuleViolationException(String code, String messageKey, Object... arguments) {
        super(code, messageKey, arguments);
    }
}
