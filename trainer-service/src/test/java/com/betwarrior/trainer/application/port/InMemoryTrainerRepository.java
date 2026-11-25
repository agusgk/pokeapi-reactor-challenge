package com.betwarrior.trainer.application.port;

import com.betwarrior.trainer.application.port.out.TrainerRepository;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.util.HashMap;
import java.util.Map;
import reactor.core.publisher.Mono;

public class InMemoryTrainerRepository implements TrainerRepository {

    private final Map<TrainerId, Trainer> trainers = new HashMap<>();

    @Override
    public Mono<Trainer> findById(TrainerId id) {
        return Mono.fromSupplier(() -> trainers.get(id)).map(this::copyOf);
    }

    @Override
    public Mono<Void> save(Trainer trainer) {
        return Mono.fromRunnable(() -> trainers.put(trainer.id(), copyOf(trainer)));
    }

    private Trainer copyOf(Trainer trainer) {
        long version = trainer.version() == null ? 0 : trainer.version();
        return Trainer.restore(trainer.id(), version, trainer.storage());
    }
}
