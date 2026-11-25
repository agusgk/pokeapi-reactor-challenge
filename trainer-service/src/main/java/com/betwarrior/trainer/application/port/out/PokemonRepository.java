package com.betwarrior.trainer.application.port.out;

import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.util.Collection;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PokemonRepository {

    Mono<Void> add(PokemonInstance pokemon);

    Mono<Void> update(PokemonInstance pokemon);

    Mono<PokemonInstance> findById(PokemonId id);

    Flux<PokemonInstance> findAllById(Collection<PokemonId> ids);

    Flux<PokemonInstance> findBoxed(TrainerId trainerId, long offset, int limit);

    Mono<Long> countBoxed(TrainerId trainerId);
}
