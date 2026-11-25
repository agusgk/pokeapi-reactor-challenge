package com.betwarrior.trainer.domain.pokemon;

import java.util.Objects;

public record Item(String name, boolean pokeball) {

    public Item {
        Objects.requireNonNull(name);
    }
}
