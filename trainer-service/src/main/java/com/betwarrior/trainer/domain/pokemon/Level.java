package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.exception.RuleViolationException;

public record Level(int value) {

    private static final int MIN = 1;
    private static final int MAX = 100;

    public Level {
        if (value < MIN || value > MAX) {
            throw new RuleViolationException("INVALID_LEVEL",
                    "error.level.out-of-range", MIN, MAX, value);
        }
    }
}
