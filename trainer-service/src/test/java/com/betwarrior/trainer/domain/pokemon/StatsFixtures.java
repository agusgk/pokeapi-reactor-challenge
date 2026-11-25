package com.betwarrior.trainer.domain.pokemon;

public final class StatsFixtures {

    private StatsFixtures() {
    }

    public static Stats allAt(int value) {
        return new Stats(value, value, value, value, value, value);
    }

    public static Stats zeroExcept(Stat stat, int value) {
        return new Stats(
                stat == Stat.HP ? value : 0,
                stat == Stat.ATTACK ? value : 0,
                stat == Stat.DEFENSE ? value : 0,
                stat == Stat.SPECIAL_ATTACK ? value : 0,
                stat == Stat.SPECIAL_DEFENSE ? value : 0,
                stat == Stat.SPEED ? value : 0);
    }
}
