package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.exception.RuleViolationException;

record StatRange(int min, int max, String code) {

    void check(Stats stats) {
        for (Stat stat : Stat.values()) {
            check(stat, stats.of(stat));
        }
    }

    private void check(Stat stat, int value) {
        if (value < min || value > max) {
            throw new RuleViolationException(code,
                    "%s must be between %d and %d but was %d".formatted(stat, min, max, value));
        }
    }
}
