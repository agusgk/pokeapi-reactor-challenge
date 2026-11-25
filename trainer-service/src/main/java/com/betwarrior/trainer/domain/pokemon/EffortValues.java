package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.exception.RuleViolationException;

public record EffortValues(Stats values) {

    private static final String CODE = "INVALID_EFFORT_VALUES";
    private static final StatRange RANGE = new StatRange(0, 252, CODE);
    private static final int MAX_TOTAL = 510;

    public EffortValues {
        RANGE.check(values);
        if (values.total() > MAX_TOTAL) {
            throw new RuleViolationException(CODE,
                    "Effort values must add up to %d at most but were %d".formatted(MAX_TOTAL, values.total()));
        }
    }

    public static EffortValues none() {
        return new EffortValues(new Stats(0, 0, 0, 0, 0, 0));
    }

    public int of(Stat stat) {
        return values.of(stat);
    }
}
