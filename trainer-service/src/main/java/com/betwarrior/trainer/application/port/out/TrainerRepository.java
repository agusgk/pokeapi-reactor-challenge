package com.betwarrior.trainer.application.port.out;

import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import reactor.core.publisher.Mono;

public interface TrainerRepository {

    Mono<Trainer> findById(TrainerId id);

    Mono<Void> save(Trainer trainer);

    default Mono<Trainer> findOrRegister(TrainerId id) {
        return findById(id).switchIfEmpty(Mono.fromSupplier(() -> Trainer.register(id)));
    }
}
