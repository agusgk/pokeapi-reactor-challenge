package com.betwarrior.trainer.application.usecase;

import com.betwarrior.trainer.application.port.FakeCatalog;
import com.betwarrior.trainer.application.port.InMemoryPokemonRepository;
import com.betwarrior.trainer.application.port.InMemoryTrainerRepository;
import com.betwarrior.trainer.application.port.out.UnitOfWork;
import com.betwarrior.trainer.domain.pokemon.EffortValues;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.Level;
import com.betwarrior.trainer.domain.pokemon.MoveSet;
import com.betwarrior.trainer.domain.pokemon.PokemonFixtures;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.StoragePolicy;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import reactor.core.publisher.Mono;

abstract class UseCaseTestSupport {

    static final Instant NOW = Instant.parse("2024-05-01T12:00:00Z");
    static final TrainerId ASH = new TrainerId(UUID.randomUUID());
    static final TrainerId MISTY = new TrainerId(UUID.randomUUID());
    static final StoragePolicy POLICY = new StoragePolicy(2, 3);

    final FakeCatalog catalog = new FakeCatalog();
    final InMemoryTrainerRepository trainers = new InMemoryTrainerRepository();
    final InMemoryPokemonRepository pokemon = new InMemoryPokemonRepository(trainers);
    final UnitOfWork unitOfWork = new UnitOfWork() {
        @Override
        public <T> Mono<T> execute(Supplier<Mono<T>> work) {
            return Mono.defer(() -> {
                catalog.transactionInProgress(true);
                return work.get();
            }).doOnTerminate(() -> catalog.transactionInProgress(false));
        }
    };
    final CapturePokemon capturePokemon = new CapturePokemon(catalog, catalog, trainers, pokemon, unitOfWork, POLICY,
            Clock.fixed(NOW, ZoneOffset.UTC));

    PokemonId capture(TrainerId trainer, String species, String ability, String move) {
        return capturePokemon.execute(command(trainer, species, ability, move)).block().pokemon().id();
    }

    PokemonId capturePikachu(TrainerId trainer) {
        return capture(trainer, "pikachu", "static", "surf");
    }

    static CapturePokemon.Command command(TrainerId trainer, String species, String ability, String move) {
        return command(trainer, species, ability, move, null, "poke-ball", NOW);
    }

    static CapturePokemon.Command command(TrainerId trainer, String species, String ability, String move,
            String heldItem, String pokeball, Instant capturedAt) {
        return new CapturePokemon.Command(trainer, species, PokemonFixtures.genetics(Gender.MALE), EffortValues.none(),
                ability, new MoveSet(List.of(move)), heldItem,
                new CapturePokemon.Origin(pokeball, capturedAt, new Level(5), "pallet-town"));
    }
}
