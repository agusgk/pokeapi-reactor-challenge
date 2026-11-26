package com.betwarrior.trainer.application.usecase;

import com.betwarrior.trainer.application.port.out.PokemonRepository;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import reactor.core.publisher.Mono;
import com.betwarrior.trainer.application.dto.Page;

public class GetBox {

    private final PokemonRepository pokemonRepository;

    public GetBox(PokemonRepository pokemonRepository) {
        this.pokemonRepository = pokemonRepository;
    }

    public Mono<Page<PokemonInstance>> execute(TrainerId trainerId, int page, int size) {
        long offset = (long) page * size;
        return Mono.zip(
                        pokemonRepository.findBoxed(trainerId, offset, size).collectList(),
                        pokemonRepository.countBoxed(trainerId))
                .map(found -> new Page<>(found.getT1(), page, size, found.getT2()));
    }
}
