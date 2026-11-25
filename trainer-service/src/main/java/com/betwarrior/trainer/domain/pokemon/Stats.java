package com.betwarrior.trainer.domain.pokemon;

import java.util.Arrays;
import java.util.function.ToIntFunction;

public record Stats(int hp, int attack, int defense, int specialAttack, int specialDefense, int speed) {

    public static Stats from(ToIntFunction<Stat> valueOf) {
        return new Stats(
                valueOf.applyAsInt(Stat.HP),
                valueOf.applyAsInt(Stat.ATTACK),
                valueOf.applyAsInt(Stat.DEFENSE),
                valueOf.applyAsInt(Stat.SPECIAL_ATTACK),
                valueOf.applyAsInt(Stat.SPECIAL_DEFENSE),
                valueOf.applyAsInt(Stat.SPEED));
    }

    public int of(Stat stat) {
        return switch (stat) {
            case HP -> hp;
            case ATTACK -> attack;
            case DEFENSE -> defense;
            case SPECIAL_ATTACK -> specialAttack;
            case SPECIAL_DEFENSE -> specialDefense;
            case SPEED -> speed;
        };
    }

    public int total() {
        return Arrays.stream(Stat.values()).mapToInt(this::of).sum();
    }
}
