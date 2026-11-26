package com.betwarrior.trainer.domain.species;

import com.betwarrior.trainer.domain.exception.InvariantViolationException;
import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.pokemon.Stats;
import java.util.List;
import java.util.Set;

/** @param evolutionChainId null when PokeAPI has not assigned a chain to the species yet */
public record SpeciesInfo(
        int id,
        String name,
        List<String> types,
        Stats baseStats,
        List<AbilitySlot> abilities,
        Set<String> learnableMoves,
        GenderRate genderRate,
        Sprites sprites,
        Integer evolutionChainId) {

    public SpeciesInfo {
        types = List.copyOf(types);
        abilities = List.copyOf(abilities);
        learnableMoves = Set.copyOf(learnableMoves);
        if (abilities.isEmpty()) {
            throw new InvariantViolationException("error.invariant.no-abilities", name);
        }
    }

    public boolean canLearn(String move) {
        return learnableMoves.contains(move);
    }

    public AbilitySlot abilityNamed(String abilityName) {
        return abilities.stream()
                .filter(ability -> ability.name().equals(abilityName))
                .findFirst()
                .orElseThrow(() -> new RuleViolationException("ABILITY_NOT_ALLOWED",
                        "error.ability.not-allowed", name, abilityName));
    }

    public AbilitySlot abilityInSlotOrFirst(int slot) {
        return abilities.stream()
                .filter(ability -> ability.slot() == slot)
                .findFirst()
                .orElseGet(abilities::getFirst);
    }
}
