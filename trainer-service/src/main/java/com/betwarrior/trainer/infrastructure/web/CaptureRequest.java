package com.betwarrior.trainer.infrastructure.web;

import com.betwarrior.trainer.application.usecase.CapturePokemon;
import com.betwarrior.trainer.domain.pokemon.EffortValues;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.Genetics;
import com.betwarrior.trainer.domain.pokemon.IndividualValues;
import com.betwarrior.trainer.domain.pokemon.Level;
import com.betwarrior.trainer.domain.pokemon.MoveSet;
import com.betwarrior.trainer.domain.pokemon.Nature;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

record CaptureRequest(
        @Schema(description = "Species name or id", example = "pikachu") @NotNull @Slug String species,
        @Schema(example = "static") @NotNull @Slug String ability,
        @NotNull Nature nature,
        @NotNull Gender gender,
        @Schema(defaultValue = "false") boolean shiny,
        @NotNull @Valid StatsDto individualValues,
        @Schema(description = "All zero when absent") @Valid StatsDto effortValues,
        @Schema(example = "[\"thunderbolt\", \"quick-attack\"]") @NotNull List<@NotNull @Slug String> moves,
        @Schema(nullable = true, example = "leftovers") @Slug String heldItem,
        @NotNull @Valid OriginRequest origin) {

    record OriginRequest(
            @Schema(example = "ultra-ball") @NotNull @Slug String pokeball,
            @NotNull Instant capturedAt,
            @Schema(example = "15") @NotNull Integer level,
            @Schema(example = "viridian-forest") @NotBlank @Size(max = 100) String location) {

        CapturePokemon.Origin toOrigin() {
            return new CapturePokemon.Origin(normalize(pokeball), capturedAt, new Level(level), location);
        }
    }

    CapturePokemon.Command toCommand(TrainerId trainerId) {
        return new CapturePokemon.Command(
                trainerId,
                normalize(species),
                new Genetics(new IndividualValues(individualValues.toDomain()), nature, gender, shiny),
                effortValues == null ? EffortValues.none() : new EffortValues(effortValues.toDomain()),
                normalize(ability),
                new MoveSet(moves.stream().map(CaptureRequest::normalize).toList()),
                heldItem == null ? null : normalize(heldItem),
                origin.toOrigin());
    }

    private static String normalize(String slug) {
        return slug.toLowerCase(Locale.ROOT);
    }
}
