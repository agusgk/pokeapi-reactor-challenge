package com.betwarrior.trainer.infrastructure.web.dto;

import com.betwarrior.trainer.application.usecase.EvolvePokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import com.betwarrior.trainer.infrastructure.web.validation.Slug;
import com.betwarrior.trainer.infrastructure.web.validation.Slugs;

public record EvolutionRequest(
        @Schema(example = "vaporeon") @NotNull @Slug String targetSpecies,
        @Schema(nullable = true, description = "Same ability slot as the current one when absent") @Slug String ability) {

    public EvolvePokemon.Command toCommand(TrainerId trainerId, PokemonId pokemonId) {
        return new EvolvePokemon.Command(trainerId, pokemonId, Slugs.normalize(targetSpecies),
                Slugs.normalize(ability));
    }
}
