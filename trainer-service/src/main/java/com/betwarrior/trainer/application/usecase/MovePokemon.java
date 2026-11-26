package com.betwarrior.trainer.application.usecase;

import com.betwarrior.trainer.application.port.out.PokemonRepository;
import com.betwarrior.trainer.application.port.out.TrainerRepository;
import com.betwarrior.trainer.application.port.out.UnitOfWork;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.Location;
import com.betwarrior.trainer.domain.trainer.StoragePolicy;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import reactor.core.publisher.Mono;
import com.betwarrior.trainer.application.dto.Destination;
import com.betwarrior.trainer.application.dto.StoredPokemon;

public class MovePokemon {

    private final TrainerRepository trainers;
    private final PokemonRepository pokemonRepository;
    private final UnitOfWork unitOfWork;
    private final StoragePolicy storagePolicy;

    public MovePokemon(TrainerRepository trainers, PokemonRepository pokemonRepository, UnitOfWork unitOfWork,
            StoragePolicy storagePolicy) {
        this.trainers = trainers;
        this.pokemonRepository = pokemonRepository;
        this.unitOfWork = unitOfWork;
        this.storagePolicy = storagePolicy;
    }

    public Mono<StoredPokemon> execute(TrainerId trainerId, PokemonId pokemonId, Destination destination) {
        return unitOfWork.execute(() -> move(trainerId, pokemonId, destination));
    }

    private Mono<StoredPokemon> move(TrainerId trainerId, PokemonId pokemonId, Destination destination) {
        return trainers.findOrRegister(trainerId).flatMap(trainer -> {
            Location location = destination.move(pokemonId, trainer, storagePolicy);
            return trainers.save(trainer)
                    .then(pokemonRepository.findById(pokemonId))
                    .map(pokemon -> new StoredPokemon(pokemon, location));
        });
    }
}
