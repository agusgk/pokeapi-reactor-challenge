package com.betwarrior.trainer.application.usecase;

import com.betwarrior.trainer.application.port.out.PokemonRepository;
import com.betwarrior.trainer.application.port.out.TrainerRepository;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import reactor.core.publisher.Mono;
import com.betwarrior.trainer.application.dto.StoredPokemon;

public class GetPokemonDetail {

    private final TrainerRepository trainers;
    private final PokemonRepository pokemonRepository;

    public GetPokemonDetail(TrainerRepository trainers, PokemonRepository pokemonRepository) {
        this.trainers = trainers;
        this.pokemonRepository = pokemonRepository;
    }

    public Mono<StoredPokemon> execute(TrainerId trainerId, PokemonId pokemonId) {
        return trainers.findOrRegister(trainerId)
                .map(trainer -> trainer.locationOf(pokemonId))
                .flatMap(location -> pokemonRepository.findById(pokemonId)
                        .map(pokemon -> new StoredPokemon(pokemon, location)));
    }
}
