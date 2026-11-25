package com.betwarrior.trainer.domain.species;

public record EvolutionChain(EvolutionStage root) {

    public boolean allowsDirectEvolution(String from, String to) {
        return root.allowsDirectEvolution(from, to);
    }
}
