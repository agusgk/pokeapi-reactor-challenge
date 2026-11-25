package com.betwarrior.trainer.domain.species;

import java.util.List;

public record EvolutionStage(String species, List<EvolutionStage> evolvesTo) {

    public EvolutionStage {
        evolvesTo = List.copyOf(evolvesTo);
    }

    public static EvolutionStage lastStage(String species) {
        return new EvolutionStage(species, List.of());
    }

    boolean allowsDirectEvolution(String from, String to) {
        if (species.equals(from)) {
            return evolvesTo.stream().anyMatch(next -> next.species.equals(to));
        }
        return evolvesTo.stream().anyMatch(next -> next.allowsDirectEvolution(from, to));
    }
}
