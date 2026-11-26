package com.betwarrior.trainer.infrastructure.persistence.entity;

import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.Location;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("storage")
public record StorageRow(@Id UUID pokemonId, UUID trainerId, String location, Integer slot) {

    public static final String TEAM = "TEAM";
    public static final String BOX = "BOX";

    public PokemonId pokemon() {
        return new PokemonId(pokemonId);
    }

    public Location toLocation() {
        return TEAM.equals(location) ? Location.team(slot) : Location.box();
    }
}
