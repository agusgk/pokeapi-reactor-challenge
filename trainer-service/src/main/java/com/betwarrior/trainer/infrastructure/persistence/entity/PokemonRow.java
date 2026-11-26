package com.betwarrior.trainer.infrastructure.persistence.entity;

import com.betwarrior.trainer.domain.pokemon.CaptureMetadata;
import com.betwarrior.trainer.domain.pokemon.EffortValues;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.Genetics;
import com.betwarrior.trainer.domain.pokemon.IndividualValues;
import com.betwarrior.trainer.domain.pokemon.Level;
import com.betwarrior.trainer.domain.pokemon.MoveSet;
import com.betwarrior.trainer.domain.pokemon.Nature;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.pokemon.SpeciesRef;
import com.betwarrior.trainer.domain.pokemon.Stats;
import com.betwarrior.trainer.domain.species.AbilitySlot;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("pokemon")
public record PokemonRow(
        @Id UUID id,
        int speciesId,
        String speciesName,
        Nature nature,
        Gender gender,
        boolean shiny,
        int ivHp,
        int ivAttack,
        int ivDefense,
        int ivSpecialAttack,
        int ivSpecialDefense,
        int ivSpeed,
        int evHp,
        int evAttack,
        int evDefense,
        int evSpecialAttack,
        int evSpecialDefense,
        int evSpeed,
        int abilitySlot,
        String abilityName,
        boolean abilityHidden,
        int level,
        List<String> moves,
        String heldItem,
        UUID originalTrainerId,
        String pokeball,
        Instant capturedAt,
        int initialLevel,
        String originLocation) {

    public static PokemonRow from(PokemonInstance pokemon) {
        Genetics genetics = pokemon.genetics();
        Stats ivs = genetics.individualValues().values();
        Stats evs = pokemon.effortValues().values();
        CaptureMetadata origin = pokemon.origin();
        return new PokemonRow(
                pokemon.id().value(),
                pokemon.species().id(),
                pokemon.species().name(),
                genetics.nature(),
                genetics.gender(),
                genetics.shiny(),
                ivs.hp(), ivs.attack(), ivs.defense(), ivs.specialAttack(), ivs.specialDefense(), ivs.speed(),
                evs.hp(), evs.attack(), evs.defense(), evs.specialAttack(), evs.specialDefense(), evs.speed(),
                pokemon.ability().slot(),
                pokemon.ability().name(),
                pokemon.ability().hidden(),
                pokemon.level().value(),
                pokemon.moves().names(),
                pokemon.heldItem().orElse(null),
                origin.originalTrainer().value(),
                origin.pokeball(),
                origin.capturedAt(),
                origin.initialLevel().value(),
                origin.originLocation());
    }

    public PokemonInstance toDomain() {
        return new PokemonInstance(
                new PokemonId(id),
                new SpeciesRef(speciesId, speciesName),
                new Genetics(individualValues(), nature, gender, shiny),
                effortValues(),
                new AbilitySlot(abilitySlot, abilityName, abilityHidden),
                new Level(level),
                new MoveSet(moves),
                Optional.ofNullable(heldItem),
                new CaptureMetadata(new TrainerId(originalTrainerId), pokeball, capturedAt, new Level(initialLevel),
                        originLocation));
    }

    private IndividualValues individualValues() {
        return new IndividualValues(
                new Stats(ivHp, ivAttack, ivDefense, ivSpecialAttack, ivSpecialDefense, ivSpeed));
    }

    private EffortValues effortValues() {
        return new EffortValues(new Stats(evHp, evAttack, evDefense, evSpecialAttack, evSpecialDefense, evSpeed));
    }
}
