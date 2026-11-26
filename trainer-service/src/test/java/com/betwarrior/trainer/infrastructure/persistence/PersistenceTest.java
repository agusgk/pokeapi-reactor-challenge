package com.betwarrior.trainer.infrastructure.persistence;

import static com.betwarrior.trainer.domain.pokemon.PokemonFixtures.captured;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.gyarados;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.magikarp;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.magikarpChain;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.pikachu;
import static org.assertj.core.api.Assertions.assertThat;

import com.betwarrior.trainer.application.exception.ConcurrentUpdateException;
import com.betwarrior.trainer.application.port.out.PokemonRepository;
import com.betwarrior.trainer.application.port.out.TrainerRepository;
import com.betwarrior.trainer.application.port.out.UnitOfWork;
import com.betwarrior.trainer.domain.exception.StorageFullException;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.trainer.Location;
import com.betwarrior.trainer.domain.trainer.StoragePolicy;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import com.betwarrior.trainer.infrastructure.PostgresContainerConfiguration;
import com.betwarrior.trainer.infrastructure.config.PersistenceConfiguration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.test.autoconfigure.data.r2dbc.DataR2dbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.TestPropertySource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

@DataR2dbcTest
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@Import({PostgresContainerConfiguration.class, PersistenceConfiguration.class})
@TestPropertySource(properties = {"trainer.concurrency.max-retries=20", "trainer.concurrency.backoff=5ms",
    "trainer.concurrency.max-backoff=50ms"})
class PersistenceTest {

    private static final StoragePolicy POLICY = new StoragePolicy(6, 30);

    @Autowired
    private TrainerRepository trainers;
    @Autowired
    private PokemonRepository pokemonRepository;
    @Autowired
    private UnitOfWork unitOfWork;
    @Autowired
    private DatabaseClient database;

    private final TrainerId ash = new TrainerId(UUID.randomUUID());

    @Test
    void restoresASpecimenExactlyAsItWasStored() {
        PokemonInstance pokemon = pikachuSpecimen();

        pokemonRepository.add(pokemon).block();

        StepVerifier.create(pokemonRepository.findById(pokemon.id())).expectNext(pokemon).verifyComplete();
    }

    @Test
    void updatesASpecimen() {
        PokemonInstance magikarp = captured(magikarp(), "swift-swim", Gender.FEMALE, "splash");
        pokemonRepository.add(magikarp).block();
        PokemonInstance gyarados = magikarp.evolveTo(gyarados(), magikarpChain());

        pokemonRepository.update(gyarados).block();

        StepVerifier.create(pokemonRepository.findById(magikarp.id())).expectNext(gyarados).verifyComplete();
    }

    @Test
    void isEmptyForAnUnknownSpecimen() {
        StepVerifier.create(pokemonRepository.findById(PokemonId.random())).verifyComplete();
        StepVerifier.create(pokemonRepository.findAllById(List.of())).verifyComplete();
    }

    @Test
    void restoresTheStorageOfATrainer() {
        for (int i = 0; i < 7; i++) {
            capture().block();
        }

        Trainer restored = trainers.findById(ash).block();

        assertThat(restored.team()).containsOnlyKeys(1, 2, 3, 4, 5, 6);
        assertThat(restored.storage()).hasSize(7).containsValue(Location.box());
    }

    @Test
    void storesTheMovementsOfATrainer() {
        PokemonId pokemon = capture().block();
        Trainer trainer = trainers.findById(ash).block();
        trainer.moveToBox(pokemon, POLICY);

        trainers.save(trainer).block();

        assertThat(trainers.findById(ash).block().locationOf(pokemon)).isEqualTo(Location.box());
    }

    @Test
    void forgetsThePokemonATrainerNoLongerHas() {
        PokemonId kept = capture().block();
        PokemonId released = capture().block();

        trainers.save(without(released, trainers.findById(ash).block())).block();

        assertThat(trainers.findById(ash).block().storage()).containsOnlyKeys(kept);
    }

    @Test
    void aPokemonCanChangeOwner() {
        PokemonId traded = capture().block();
        Trainer misty = Trainer.register(new TrainerId(UUID.randomUUID()));
        misty.capture(traded, POLICY);

        trainers.save(without(traded, trainers.findById(ash).block())).then(trainers.save(misty)).block();

        assertThat(trainers.findById(ash).block().storage()).isEmpty();
        assertThat(trainers.findById(misty.id()).block().storage()).containsOnlyKeys(traded);
    }

    @Test
    void pagesTheBoxInTheOrderPokemonArrived() {
        List<PokemonId> arrivals = Flux.range(0, 9).concatMap(i -> capture()).collectList().block();

        assertThat(boxedIds(0, 2)).containsExactlyElementsOf(arrivals.subList(6, 8));
        assertThat(boxedIds(2, 2)).containsExactlyElementsOf(arrivals.subList(8, 9));
        assertThat(pokemonRepository.countBoxed(ash).block()).isEqualTo(3);
    }

    @Test
    void rejectsAStaleTrainer() {
        capture().block();
        Trainer first = trainers.findById(ash).block();
        Trainer stale = trainers.findById(ash).block();
        trainers.save(first).block();

        StepVerifier.create(trainers.save(stale)).verifyError(OptimisticLockingFailureException.class);
    }

    @Test
    void theDatabaseForbidsTwoPokemonInTheSameSlot() {
        capture().block();
        PokemonInstance intruder = pikachuSpecimen();
        pokemonRepository.add(intruder).block();

        StepVerifier.create(database.sql("""
                        INSERT INTO storage (pokemon_id, trainer_id, location, slot)
                        VALUES (:pokemon, :trainer, 'TEAM', 1)""")
                        .bind("pokemon", intruder.id().value())
                        .bind("trainer", ash.value())
                        .then())
                .verifyError(DuplicateKeyException.class);
    }

    @Test
    void concurrentCapturesNeverShareASlot() {
        Flux.range(0, 10)
                .flatMap(i -> capture().subscribeOn(Schedulers.parallel()), 10)
                .blockLast();

        Trainer trainer = trainers.findById(ash).block();
        assertThat(trainer.team()).hasSize(6);
        assertThat(trainer.storage()).hasSize(10);
    }

    @Test
    void concurrentCapturesNeverExceedTheLimits() {
        StoragePolicy twoPlaces = new StoragePolicy(1, 1);

        List<Boolean> accepted = Flux.range(0, 6)
                .flatMap(i -> capture(twoPlaces).subscribeOn(Schedulers.parallel())
                        .thenReturn(true)
                        .onErrorReturn(StorageFullException.class, false), 6)
                .collectList()
                .block();

        assertThat(accepted.stream().filter(Boolean::booleanValue)).hasSize(2);
        assertThat(trainers.findById(ash).block().storage()).hasSize(2);
    }

    @Test
    void aFailedUnitOfWorkLeavesNothingBehind() {
        PokemonInstance pokemon = pikachuSpecimen();

        StepVerifier.create(unitOfWork.execute(() -> pokemonRepository.add(pokemon)
                        .then(Mono.error(new IllegalStateException("boom")))))
                .verifyError(IllegalStateException.class);

        StepVerifier.create(pokemonRepository.findById(pokemon.id())).verifyComplete();
    }

    @Test
    void givesUpWhenCollisionsPersist() {
        AtomicInteger attempts = new AtomicInteger();

        StepVerifier.create(unitOfWork.execute(() -> {
                    attempts.incrementAndGet();
                    return Mono.error(new OptimisticLockingFailureException("stale"));
                }))
                .verifyError(ConcurrentUpdateException.class);

        assertThat(attempts).hasValue(21);
    }

    private Trainer without(PokemonId pokemon, Trainer trainer) {
        Map<PokemonId, Location> remaining = new HashMap<>(trainer.storage());
        remaining.remove(pokemon);
        return Trainer.restore(trainer.id(), trainer.version(), remaining);
    }

    private List<PokemonId> boxedIds(long offset, int limit) {
        return pokemonRepository.findBoxed(ash, offset, limit).map(PokemonInstance::id).collectList().block();
    }

    private Mono<PokemonId> capture() {
        return capture(POLICY);
    }

    private Mono<PokemonId> capture(StoragePolicy policy) {
        PokemonInstance pokemon = pikachuSpecimen();
        return unitOfWork.execute(() -> trainers.findOrRegister(ash).flatMap(trainer -> {
            trainer.capture(pokemon.id(), policy);
            return pokemonRepository.add(pokemon).then(trainers.save(trainer)).thenReturn(pokemon.id());
        }));
    }

    private PokemonInstance pikachuSpecimen() {
        return captured(pikachu(), "static", Gender.MALE, "surf", "quick-attack");
    }
}
