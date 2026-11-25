package com.betwarrior.trainer.domain.species;

public record Sprites(String normal, String shiny) {

    public String forShiny(boolean isShiny) {
        return isShiny && shiny != null ? shiny : normal;
    }
}
