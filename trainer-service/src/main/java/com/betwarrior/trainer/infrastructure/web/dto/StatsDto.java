package com.betwarrior.trainer.infrastructure.web.dto;

import com.betwarrior.trainer.domain.pokemon.Stats;
import jakarta.validation.constraints.NotNull;

public record StatsDto(
        @NotNull Integer hp,
        @NotNull Integer attack,
        @NotNull Integer defense,
        @NotNull Integer specialAttack,
        @NotNull Integer specialDefense,
        @NotNull Integer speed) {

    static StatsDto from(Stats stats) {
        return new StatsDto(stats.hp(), stats.attack(), stats.defense(), stats.specialAttack(),
                stats.specialDefense(), stats.speed());
    }

    Stats toDomain() {
        return new Stats(hp, attack, defense, specialAttack, specialDefense, speed);
    }
}
