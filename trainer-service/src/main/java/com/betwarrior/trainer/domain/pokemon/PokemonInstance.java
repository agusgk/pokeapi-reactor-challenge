package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.species.AbilitySlot;
import com.betwarrior.trainer.domain.species.EvolutionChain;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import java.util.Objects;
import java.util.Optional;

/** Immutable: evolving returns the new state of the same specimen. */
public record PokemonInstance(
        PokemonId id,
        SpeciesRef species,
        Genetics genetics,
        EffortValues effortValues,
        AbilitySlot ability,
        Level level,
        MoveSet moves,
        Optional<String> heldItem,
        CaptureMetadata origin) {

    public PokemonInstance {
        Objects.requireNonNull(id);
        Objects.requireNonNull(species);
        Objects.requireNonNull(genetics);
        Objects.requireNonNull(effortValues);
        Objects.requireNonNull(ability);
        Objects.requireNonNull(level);
        Objects.requireNonNull(moves);
        Objects.requireNonNull(heldItem);
        Objects.requireNonNull(origin);
    }

    public static PokemonInstance capture(PokemonId id, SpeciesInfo species, Genetics genetics,
            EffortValues effortValues, String ability, MoveSet moves, String heldItem, CaptureMetadata origin) {
        requireGenderAllowedBy(species, genetics.gender());
        moves.requireLearnableBy(species);
        return new PokemonInstance(id, SpeciesRef.to(species), genetics, effortValues, species.abilityNamed(ability),
                origin.initialLevel(), moves, Optional.ofNullable(heldItem), origin);
    }

    public PokemonInstance evolveTo(SpeciesInfo target, EvolutionChain chain) {
        return evolve(target, chain, target.abilityInSlotOrFirst(ability.slot()));
    }

    public PokemonInstance evolveTo(SpeciesInfo target, EvolutionChain chain, String chosenAbility) {
        return evolve(target, chain, target.abilityNamed(chosenAbility));
    }

    public Stats statsWith(Stats baseStats) {
        return StatFormula.calculate(baseStats, genetics.individualValues(), effortValues, level, genetics.nature());
    }

    private PokemonInstance evolve(SpeciesInfo target, EvolutionChain chain, AbilitySlot newAbility) {
        if (!chain.allowsDirectEvolution(species.name(), target.name())) {
            throw new RuleViolationException("INVALID_EVOLUTION",
                    "%s does not evolve directly into %s".formatted(species.name(), target.name()));
        }
        requireGenderAllowedBy(target, genetics.gender());
        return new PokemonInstance(id, SpeciesRef.to(target), genetics, effortValues, newAbility, level, moves,
                heldItem, origin);
    }

    private static void requireGenderAllowedBy(SpeciesInfo species, Gender gender) {
        if (!species.genderRate().allows(gender)) {
            throw new RuleViolationException("GENDER_NOT_ALLOWED",
                    "%s cannot be %s".formatted(species.name(), gender));
        }
    }
}
