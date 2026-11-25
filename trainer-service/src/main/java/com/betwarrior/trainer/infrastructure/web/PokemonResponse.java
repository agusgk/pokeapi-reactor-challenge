package com.betwarrior.trainer.infrastructure.web;

import com.betwarrior.trainer.application.usecase.StoredPokemon;
import com.betwarrior.trainer.domain.pokemon.CaptureMetadata;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.Nature;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.pokemon.SpeciesRef;
import com.betwarrior.trainer.domain.species.AbilitySlot;
import com.betwarrior.trainer.domain.trainer.Location;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

record PokemonResponse(
        UUID id,
        SpeciesResponse species,
        AbilityResponse ability,
        Nature nature,
        Gender gender,
        boolean shiny,
        int level,
        StatsDto individualValues,
        StatsDto effortValues,
        List<String> moves,
        String heldItem,
        OriginResponse origin,
        LocationResponse location) {

    record SpeciesResponse(int id, String name) {

        static SpeciesResponse from(SpeciesRef species) {
            return new SpeciesResponse(species.id(), species.name());
        }
    }

    record AbilityResponse(String name, boolean hidden) {

        static AbilityResponse from(AbilitySlot ability) {
            return new AbilityResponse(ability.name(), ability.hidden());
        }
    }

    record OriginResponse(UUID originalTrainerId, String pokeball, Instant capturedAt, int level, String location) {

        static OriginResponse from(CaptureMetadata origin) {
            return new OriginResponse(origin.originalTrainer().value(), origin.pokeball(), origin.capturedAt(),
                    origin.initialLevel().value(), origin.originLocation());
        }
    }

    static PokemonResponse from(StoredPokemon stored) {
        return from(stored.pokemon(), stored.location());
    }

    static PokemonResponse from(PokemonInstance pokemon, Location location) {
        return new PokemonResponse(
                pokemon.id().value(),
                SpeciesResponse.from(pokemon.species()),
                AbilityResponse.from(pokemon.ability()),
                pokemon.genetics().nature(),
                pokemon.genetics().gender(),
                pokemon.genetics().shiny(),
                pokemon.level().value(),
                StatsDto.from(pokemon.genetics().individualValues().values()),
                StatsDto.from(pokemon.effortValues().values()),
                pokemon.moves().names(),
                pokemon.heldItem().orElse(null),
                OriginResponse.from(pokemon.origin()),
                LocationResponse.from(location));
    }
}
