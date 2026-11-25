package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import java.util.HashSet;
import java.util.List;

public record MoveSet(List<String> names) {

    private static final String CODE = "INVALID_MOVES";
    private static final int MIN = 1;
    private static final int MAX = 4;

    public MoveSet {
        names = List.copyOf(names);
        if (names.size() < MIN || names.size() > MAX) {
            throw new RuleViolationException(CODE,
                    "A pokemon must know between %d and %d moves but has %d".formatted(MIN, MAX, names.size()));
        }
        if (new HashSet<>(names).size() < names.size()) {
            throw new RuleViolationException(CODE, "Moves cannot be repeated: " + names);
        }
    }

    void requireLearnableBy(SpeciesInfo species) {
        List<String> unlearnable = names.stream().filter(move -> !species.canLearn(move)).toList();
        if (!unlearnable.isEmpty()) {
            throw new RuleViolationException("MOVE_NOT_LEARNABLE",
                    "%s cannot learn %s".formatted(species.name(), unlearnable));
        }
    }
}
