package com.betwarrior.trainer.domain.pokemon;

/** Official formula used since generation III. Every division is an integer division on purpose. */
final class StatFormula {

    private static final int SHEDINJA_BASE_HP = 1;

    private StatFormula() {
    }

    static Stats calculate(Stats base, IndividualValues ivs, EffortValues evs, Level level, Nature nature) {
        return Stats.from(stat -> {
            int growth = (2 * base.of(stat) + ivs.of(stat) + evs.of(stat) / 4) * level.value() / 100;
            return stat == Stat.HP
                    ? hitPoints(base.hp(), growth, level)
                    : (growth + 5) * nature.percentageFor(stat) / 100;
        });
    }

    private static int hitPoints(int baseHp, int growth, Level level) {
        return baseHp == SHEDINJA_BASE_HP ? 1 : growth + level.value() + 10;
    }
}
