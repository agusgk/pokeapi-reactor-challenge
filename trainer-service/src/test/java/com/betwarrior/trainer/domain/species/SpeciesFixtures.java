package com.betwarrior.trainer.domain.species;

import com.betwarrior.trainer.domain.pokemon.Stats;
import java.util.List;
import java.util.Set;

public final class SpeciesFixtures {

    private static final int HALF_FEMALE = 4;
    private static final int ONE_EIGHTH_FEMALE = 1;

    private SpeciesFixtures() {
    }

    public static SpeciesInfo pikachu() {
        return species(25, "pikachu", List.of("electric"), new Stats(35, 55, 40, 50, 50, 90), HALF_FEMALE, 10,
                List.of(new AbilitySlot(1, "static", false), new AbilitySlot(3, "lightning-rod", true)),
                Set.of("thunderbolt", "quick-attack", "iron-tail", "surf", "tail-whip"));
    }

    public static SpeciesInfo eevee() {
        return species(133, "eevee", List.of("normal"), new Stats(55, 55, 50, 45, 65, 55), ONE_EIGHTH_FEMALE, 67,
                List.of(new AbilitySlot(1, "run-away", false), new AbilitySlot(2, "adaptability", false),
                        new AbilitySlot(3, "anticipation", true)),
                Set.of("tackle", "bite"));
    }

    public static SpeciesInfo vaporeon() {
        return species(134, "vaporeon", List.of("water"), new Stats(130, 65, 60, 110, 95, 65), ONE_EIGHTH_FEMALE, 67,
                List.of(new AbilitySlot(1, "water-absorb", false), new AbilitySlot(3, "hydration", true)),
                Set.of("surf", "bite"));
    }

    public static SpeciesInfo magikarp() {
        return species(129, "magikarp", List.of("water"), new Stats(20, 10, 55, 15, 20, 80), HALF_FEMALE, 64,
                List.of(new AbilitySlot(1, "swift-swim", false), new AbilitySlot(3, "rattled", true)),
                Set.of("splash", "tackle"));
    }

    public static SpeciesInfo gyarados() {
        return species(130, "gyarados", List.of("water", "flying"), new Stats(95, 125, 79, 60, 100, 81), HALF_FEMALE, 64,
                List.of(new AbilitySlot(1, "intimidate", false), new AbilitySlot(3, "moxie", true)),
                Set.of("hydro-pump", "tackle"));
    }

    public static SpeciesInfo kirlia() {
        return species(281, "kirlia", List.of("psychic", "fairy"), new Stats(38, 35, 35, 65, 55, 50), HALF_FEMALE, 140,
                List.of(new AbilitySlot(1, "synchronize", false)), Set.of("confusion"));
    }

    public static SpeciesInfo gallade() {
        return species(475, "gallade", List.of("psychic", "fighting"), new Stats(68, 125, 65, 65, 115, 80), 0, 140,
                List.of(new AbilitySlot(1, "steadfast", false)), Set.of("confusion"));
    }

    public static EvolutionChain eeveeChain() {
        return new EvolutionChain(new EvolutionStage("eevee", List.of(
                EvolutionStage.lastStage("vaporeon"),
                EvolutionStage.lastStage("jolteon"),
                EvolutionStage.lastStage("flareon"))));
    }

    public static EvolutionChain magikarpChain() {
        return new EvolutionChain(new EvolutionStage("magikarp", List.of(EvolutionStage.lastStage("gyarados"))));
    }

    public static EvolutionChain bulbasaurChain() {
        return new EvolutionChain(new EvolutionStage("bulbasaur", List.of(
                new EvolutionStage("ivysaur", List.of(EvolutionStage.lastStage("venusaur"))))));
    }

    public static EvolutionChain kirliaChain() {
        return new EvolutionChain(new EvolutionStage("ralts", List.of(
                new EvolutionStage("kirlia", List.of(
                        EvolutionStage.lastStage("gardevoir"), EvolutionStage.lastStage("gallade"))))));
    }

    private static SpeciesInfo species(int id, String name, List<String> types, Stats baseStats, int genderRate,
            int evolutionChainId, List<AbilitySlot> abilities, Set<String> moves) {
        Sprites sprites = new Sprites("https://sprites/" + name + ".png", "https://sprites/shiny/" + name + ".png");
        return new SpeciesInfo(id, name, types, baseStats, abilities, moves, new GenderRate(genderRate), sprites,
                evolutionChainId);
    }
}
