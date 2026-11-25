package com.betwarrior.trainer.application.usecase;

import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.trainer.Location;

public record StoredPokemon(PokemonInstance pokemon, Location location) {
}
