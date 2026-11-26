package com.betwarrior.trainer.application.dto;

import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.trainer.Location;

public record StoredPokemon(PokemonInstance pokemon, Location location) {
}
