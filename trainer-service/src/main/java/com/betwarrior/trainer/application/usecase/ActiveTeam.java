package com.betwarrior.trainer.application.usecase;

import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.pokemon.Stats;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import java.util.List;
import java.util.Optional;

public record ActiveTeam(List<Member> members) {

    public boolean degraded() {
        return members.stream().anyMatch(member -> member.species().isEmpty());
    }

    public record Member(int slot, PokemonInstance pokemon, Optional<SpeciesInfo> species) {

        public Optional<Stats> stats() {
            return species.map(SpeciesInfo::baseStats).map(pokemon::statsWith);
        }
    }
}
