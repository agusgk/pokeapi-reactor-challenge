package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.species.SpeciesInfo;

public record SpeciesRef(int id, String name) {

    static SpeciesRef to(SpeciesInfo species) {
        return new SpeciesRef(species.id(), species.name());
    }
}
