package com.betwarrior.trainer.application.port;

import com.betwarrior.trainer.application.port.out.PokemonRepository;
import com.betwarrior.trainer.application.port.out.TrainerRepository;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.trainer.Location;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class InMemoryPokemonRepository implements PokemonRepository {

    private final Map<PokemonId, PokemonInstance> pokemon = new LinkedHashMap<>();
    private final TrainerRepository trainers;

    public InMemoryPokemonRepository(TrainerRepository trainers) {
        this.trainers = trainers;
    }

    @Override
    public Mono<Void> add(PokemonInstance instance) {
        return Mono.fromRunnable(() -> pokemon.put(instance.id(), instance));
    }

    @Override
    public Mono<Void> update(PokemonInstance instance) {
        return Mono.fromRunnable(() -> pokemon.replace(instance.id(), instance));
    }

    @Override
    public Mono<PokemonInstance> findById(PokemonId id) {
        return Mono.fromSupplier(() -> pokemon.get(id));
    }

    @Override
    public Flux<PokemonInstance> findAllById(Collection<PokemonId> ids) {
        return Flux.defer(() -> Flux.fromIterable(pokemon.values())).filter(found -> ids.contains(found.id()));
    }

    @Override
    public Flux<PokemonInstance> findBoxed(TrainerId trainerId, long offset, int limit) {
        return boxed(trainerId).skip(offset).take(limit);
    }

    @Override
    public Mono<Long> countBoxed(TrainerId trainerId) {
        return boxed(trainerId).count();
    }

    public int size() {
        return pokemon.size();
    }

    private Flux<PokemonInstance> boxed(TrainerId trainerId) {
        return trainers.findById(trainerId).flatMapMany(trainer -> Flux.fromIterable(pokemon.values())
                .filter(found -> Location.box().equals(trainer.storage().get(found.id()))));
    }
}
