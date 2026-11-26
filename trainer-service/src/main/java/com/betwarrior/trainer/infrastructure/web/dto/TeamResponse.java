package com.betwarrior.trainer.infrastructure.web.dto;

import com.betwarrior.trainer.application.dto.ActiveTeam;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import com.betwarrior.trainer.domain.trainer.Location;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record TeamResponse(
        @Schema(description = "True when some species could not be fetched from PokeAPI") boolean degraded,
        List<MemberResponse> members) {

    record MemberResponse(
            int slot,
            PokemonResponse pokemon,
            @Schema(nullable = true, description = "Null when PokeAPI is not available") SpeciesDetail species,
            @Schema(nullable = true, description = "Null when PokeAPI is not available") StatsDto stats) {

        static MemberResponse from(ActiveTeam.Member member) {
            boolean shiny = member.pokemon().genetics().shiny();
            return new MemberResponse(
                    member.slot(),
                    PokemonResponse.from(member.pokemon(), Location.team(member.slot())),
                    member.species().map(species -> SpeciesDetail.from(species, shiny)).orElse(null),
                    member.stats().map(StatsDto::from).orElse(null));
        }
    }

    record SpeciesDetail(List<String> types, StatsDto baseStats, String sprite) {

        static SpeciesDetail from(SpeciesInfo species, boolean shiny) {
            return new SpeciesDetail(species.types(), StatsDto.from(species.baseStats()),
                    species.sprites().forShiny(shiny));
        }
    }

    public static TeamResponse from(ActiveTeam team) {
        return new TeamResponse(team.degraded(), team.members().stream().map(MemberResponse::from).toList());
    }
}
