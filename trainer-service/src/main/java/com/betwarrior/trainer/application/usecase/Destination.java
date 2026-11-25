package com.betwarrior.trainer.application.usecase;

import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.Location;
import com.betwarrior.trainer.domain.trainer.StoragePolicy;
import com.betwarrior.trainer.domain.trainer.Trainer;

public sealed interface Destination {

    record Box() implements Destination {
    }

    record FirstFreeTeamSlot() implements Destination {
    }

    record TeamSlot(int slot) implements Destination {
    }

    default Location move(PokemonId pokemon, Trainer trainer, StoragePolicy policy) {
        return switch (this) {
            case Box() -> trainer.moveToBox(pokemon, policy);
            case FirstFreeTeamSlot() -> trainer.moveToTeam(pokemon, policy);
            case TeamSlot(int slot) -> trainer.moveToTeam(pokemon, slot, policy);
        };
    }
}
