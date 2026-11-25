package com.betwarrior.trainer.domain.pokemon;

import static com.betwarrior.trainer.domain.pokemon.Stat.ATTACK;
import static com.betwarrior.trainer.domain.pokemon.Stat.DEFENSE;
import static com.betwarrior.trainer.domain.pokemon.Stat.SPECIAL_ATTACK;
import static com.betwarrior.trainer.domain.pokemon.Stat.SPECIAL_DEFENSE;
import static com.betwarrior.trainer.domain.pokemon.Stat.SPEED;

/** The five natures that raise and lower the same stat are neutral. */
public enum Nature {
    HARDY(ATTACK, ATTACK),
    LONELY(ATTACK, DEFENSE),
    BRAVE(ATTACK, SPEED),
    ADAMANT(ATTACK, SPECIAL_ATTACK),
    NAUGHTY(ATTACK, SPECIAL_DEFENSE),
    BOLD(DEFENSE, ATTACK),
    DOCILE(DEFENSE, DEFENSE),
    RELAXED(DEFENSE, SPEED),
    IMPISH(DEFENSE, SPECIAL_ATTACK),
    LAX(DEFENSE, SPECIAL_DEFENSE),
    TIMID(SPEED, ATTACK),
    HASTY(SPEED, DEFENSE),
    SERIOUS(SPEED, SPEED),
    JOLLY(SPEED, SPECIAL_ATTACK),
    NAIVE(SPEED, SPECIAL_DEFENSE),
    MODEST(SPECIAL_ATTACK, ATTACK),
    MILD(SPECIAL_ATTACK, DEFENSE),
    QUIET(SPECIAL_ATTACK, SPEED),
    BASHFUL(SPECIAL_ATTACK, SPECIAL_ATTACK),
    RASH(SPECIAL_ATTACK, SPECIAL_DEFENSE),
    CALM(SPECIAL_DEFENSE, ATTACK),
    GENTLE(SPECIAL_DEFENSE, DEFENSE),
    SASSY(SPECIAL_DEFENSE, SPEED),
    CAREFUL(SPECIAL_DEFENSE, SPECIAL_ATTACK),
    QUIRKY(SPECIAL_DEFENSE, SPECIAL_DEFENSE);

    private static final int UNMODIFIED = 100;
    private static final int MODIFIER = 10;

    private final Stat raised;
    private final Stat lowered;

    Nature(Stat raised, Stat lowered) {
        this.raised = raised;
        this.lowered = lowered;
    }

    public Stat raised() {
        return raised;
    }

    public Stat lowered() {
        return lowered;
    }

    public int percentageFor(Stat stat) {
        int percentage = UNMODIFIED;
        if (stat == raised) {
            percentage += MODIFIER;
        }
        if (stat == lowered) {
            percentage -= MODIFIER;
        }
        return percentage;
    }
}
