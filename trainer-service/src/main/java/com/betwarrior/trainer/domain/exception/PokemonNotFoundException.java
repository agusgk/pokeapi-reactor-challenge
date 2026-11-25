package com.betwarrior.trainer.domain.exception;

import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.TrainerId;

public class PokemonNotFoundException extends DomainException {

    public PokemonNotFoundException(TrainerId trainer, PokemonId pokemon) {
        super("POKEMON_NOT_FOUND", "Trainer %s has no pokemon %s".formatted(trainer.value(), pokemon.value()));
    }
}
