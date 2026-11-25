package com.betwarrior.trainer.infrastructure.persistence;

import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.Location;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("storage")
record StorageRow(@Id UUID pokemonId, UUID trainerId, String location, Integer slot) {

    static final String TEAM = "TEAM";
    static final String BOX = "BOX";

    PokemonId pokemon() {
        return new PokemonId(pokemonId);
    }

    Location toLocation() {
        return TEAM.equals(location) ? Location.team(slot) : Location.box();
    }
}
