package com.betwarrior.trainer.domain.pokemon;

import java.util.Objects;
import java.util.UUID;

public record PokemonId(UUID value) {

    public PokemonId {
        Objects.requireNonNull(value);
    }

    public static PokemonId random() {
        return new PokemonId(UUID.randomUUID());
    }
}
