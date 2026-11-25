package com.betwarrior.trainer.domain.pokemon;

import java.util.Objects;

public record Genetics(IndividualValues individualValues, Nature nature, Gender gender, boolean shiny) {

    public Genetics {
        Objects.requireNonNull(individualValues);
        Objects.requireNonNull(nature);
        Objects.requireNonNull(gender);
    }
}
