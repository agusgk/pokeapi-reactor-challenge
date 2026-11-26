package com.betwarrior.trainer.infrastructure.web.dto;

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
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import com.betwarrior.trainer.infrastructure.web.validation.Slug;
import com.betwarrior.trainer.infrastructure.web.validation.Slugs;

public record CaptureRequest(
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
            @Schema(example = "viridian-forest") @NotBlank @Size(max = 100)
            @Pattern(regexp = "\\P{Cntrl}*", message = "{validation.no-control-characters}") String location) {

        CapturePokemon.Origin toOrigin() {
            return new CapturePokemon.Origin(Slugs.normalize(pokeball), capturedAt, new Level(level), location);
        }
    }

    public CapturePokemon.Command toCommand(TrainerId trainerId) {
        return new CapturePokemon.Command(
                trainerId,
                Slugs.normalize(species),
                new Genetics(new IndividualValues(individualValues.toDomain()), nature, gender, shiny),
                effortValues == null ? EffortValues.none() : new EffortValues(effortValues.toDomain()),
                Slugs.normalize(ability),
                new MoveSet(moves.stream().map(Slugs::normalize).toList()),
                Slugs.normalize(heldItem),
                origin.toOrigin());
    }
}
