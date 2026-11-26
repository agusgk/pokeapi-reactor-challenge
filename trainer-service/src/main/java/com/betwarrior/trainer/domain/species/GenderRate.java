package com.betwarrior.trainer.domain.species;

import com.betwarrior.trainer.domain.exception.InvariantViolationException;
import com.betwarrior.trainer.domain.pokemon.Gender;

/** Chance of being female in eighths, or -1 for genderless species. */
public record GenderRate(int eighthsFemale) {

    private static final int GENDERLESS = -1;
    private static final int ALWAYS_MALE = 0;
    private static final int ALWAYS_FEMALE = 8;

    public GenderRate {
        if (eighthsFemale < GENDERLESS || eighthsFemale > ALWAYS_FEMALE) {
            throw new InvariantViolationException("error.invariant.gender-rate", eighthsFemale);
        }
    }

    public boolean allows(Gender gender) {
        return switch (gender) {
            case GENDERLESS -> eighthsFemale == GENDERLESS;
            case MALE -> eighthsFemale != GENDERLESS && eighthsFemale != ALWAYS_FEMALE;
            case FEMALE -> eighthsFemale != GENDERLESS && eighthsFemale != ALWAYS_MALE;
        };
    }
}
