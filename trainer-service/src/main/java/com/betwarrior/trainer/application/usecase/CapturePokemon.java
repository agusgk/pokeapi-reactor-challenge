package com.betwarrior.trainer.application.usecase;

import com.betwarrior.trainer.application.port.out.ItemCatalog;
import com.betwarrior.trainer.application.port.out.PokemonRepository;
import com.betwarrior.trainer.application.port.out.SpeciesCatalog;
import com.betwarrior.trainer.application.port.out.TrainerRepository;
import com.betwarrior.trainer.application.port.out.UnitOfWork;
import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.pokemon.CaptureMetadata;
import com.betwarrior.trainer.domain.pokemon.EffortValues;
import com.betwarrior.trainer.domain.pokemon.Genetics;
import com.betwarrior.trainer.domain.pokemon.Item;
import com.betwarrior.trainer.domain.pokemon.Level;
import com.betwarrior.trainer.domain.pokemon.MoveSet;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import com.betwarrior.trainer.domain.trainer.Location;
import com.betwarrior.trainer.domain.trainer.StoragePolicy;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import reactor.core.publisher.Mono;

public class CapturePokemon {

    private final SpeciesCatalog speciesCatalog;
    private final ItemCatalog itemCatalog;
    private final TrainerRepository trainers;
    private final PokemonRepository pokemonRepository;
    private final UnitOfWork unitOfWork;
    private final StoragePolicy storagePolicy;
    private final Clock clock;

    public CapturePokemon(SpeciesCatalog speciesCatalog, ItemCatalog itemCatalog, TrainerRepository trainers,
            PokemonRepository pokemonRepository, UnitOfWork unitOfWork, StoragePolicy storagePolicy, Clock clock) {
        this.speciesCatalog = speciesCatalog;
        this.itemCatalog = itemCatalog;
        this.trainers = trainers;
        this.pokemonRepository = pokemonRepository;
        this.unitOfWork = unitOfWork;
        this.storagePolicy = storagePolicy;
        this.clock = clock;
    }

    public Mono<StoredPokemon> execute(Command command) {
        return createPokemon(command)
                .flatMap(pokemon -> unitOfWork.execute(() -> store(command.trainerId(), pokemon)));
    }

    private Mono<PokemonInstance> createPokemon(Command command) {
        return Mono.zip(
                        findSpecies(command.species()),
                        findItem(command.origin().pokeball()),
                        findHeldItem(command.heldItem()))
                .map(found -> createPokemon(command, found.getT1(), found.getT2(), found.getT3()));
    }

    private PokemonInstance createPokemon(Command command, SpeciesInfo species, Item pokeball,
            Optional<Item> heldItem) {
        Origin origin = command.origin();
        CaptureMetadata metadata = CaptureMetadata.register(command.trainerId(), pokeball, origin.capturedAt(),
                origin.level(), origin.location(), clock);
        return PokemonInstance.capture(PokemonId.random(), species, command.genetics(), command.effortValues(),
                command.ability(), command.moves(), heldItem.map(Item::name).orElse(null), metadata);
    }

    private Mono<StoredPokemon> store(TrainerId trainerId, PokemonInstance pokemon) {
        return trainers.findOrRegister(trainerId).flatMap(trainer -> {
            Location location = trainer.capture(pokemon.id(), storagePolicy);
            return pokemonRepository.add(pokemon)
                    .then(trainers.save(trainer))
                    .thenReturn(new StoredPokemon(pokemon, location));
        });
    }

    private Mono<SpeciesInfo> findSpecies(String species) {
        return speciesCatalog.findSpecies(species)
                .switchIfEmpty(Mono.error(() -> new RuleViolationException("UNKNOWN_SPECIES",
                        "Species %s does not exist".formatted(species))));
    }

    private Mono<Optional<Item>> findHeldItem(String name) {
        return name == null ? Mono.just(Optional.empty()) : findItem(name).map(Optional::of);
    }

    private Mono<Item> findItem(String name) {
        return itemCatalog.findItem(name)
                .switchIfEmpty(Mono.error(() -> new RuleViolationException("UNKNOWN_ITEM",
                        "Item %s does not exist".formatted(name))));
    }

    /** @param heldItem null when the pokemon holds nothing */
    public record Command(
            TrainerId trainerId,
            String species,
            Genetics genetics,
            EffortValues effortValues,
            String ability,
            MoveSet moves,
            String heldItem,
            Origin origin) {
    }

    public record Origin(String pokeball, Instant capturedAt, Level level, String location) {
    }
}
