package com.betwarrior.trainer.domain.pokemon;

public record IndividualValues(Stats values) {

    private static final StatRange RANGE = new StatRange(0, 31, "INVALID_INDIVIDUAL_VALUES");

    public IndividualValues {
        RANGE.check(values);
    }

    public int of(Stat stat) {
        return values.of(stat);
    }
}
