package com.betwarrior.trainer.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.betwarrior.trainer.application.exception.CatalogUnavailableException;
import com.betwarrior.trainer.application.port.out.UnitOfWork;
import com.betwarrior.trainer.domain.exception.DomainException;
import com.betwarrior.trainer.domain.exception.PokemonNotFoundException;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.trainer.Location;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import com.betwarrior.trainer.application.dto.Destination;
import com.betwarrior.trainer.application.dto.StoredPokemon;

class EvolvePokemonTest extends UseCaseTestSupport {

    private final EvolvePokemon evolvePokemon = new EvolvePokemon(trainers, pokemon, catalog, unitOfWork);

    @Test
    void evolvesKeepingTheSlot() {
        capturePikachu(ASH);
        PokemonId magikarp = capture(ASH, "magikarp", "swift-swim", "splash");

        StepVerifier.create(evolvePokemon.execute(command(magikarp, "gyarados", null)))
                .assertNext(stored -> {
                    assertThat(stored.pokemon().id()).isEqualTo(magikarp);
                    assertThat(stored.pokemon().species().name()).isEqualTo("gyarados");
                    assertThat(stored.pokemon().ability().name()).isEqualTo("intimidate");
                    assertThat(stored.location()).isEqualTo(Location.team(2));
                })
                .verifyComplete();
    }

    @Test
    void storesTheEvolvedPokemon() {
        PokemonId magikarp = capture(ASH, "magikarp", "swift-swim", "splash");

        evolvePokemon.execute(command(magikarp, "gyarados", null)).block();

        PokemonInstance stored = pokemon.findById(magikarp).block();
        assertThat(stored.species().name()).isEqualTo("gyarados");
        assertThat(stored.moves().names()).containsExactly("splash");
    }

    @Test
    void acceptsAnExplicitAbility() {
        PokemonId magikarp = capture(ASH, "magikarp", "swift-swim", "splash");

        StepVerifier.create(evolvePokemon.execute(command(magikarp, "gyarados", "moxie")))
                .assertNext(stored -> assertThat(stored.pokemon().ability().name()).isEqualTo("moxie"))
                .verifyComplete();
    }

    @Test
    void rejectsAnUnknownTarget() {
        PokemonId magikarp = capture(ASH, "magikarp", "swift-swim", "splash");

        verifyRejected(evolvePokemon.execute(command(magikarp, "agumon", null)), "UNKNOWN_SPECIES");
    }

    @Test
    void rejectsATargetOutsideTheChain() {
        PokemonId magikarp = capture(ASH, "magikarp", "swift-swim", "splash");

        verifyRejected(evolvePokemon.execute(command(magikarp, "vaporeon", null)), "INVALID_EVOLUTION");
    }

    @Test
    void rejectsASpeciesWithoutEvolutionChain() {
        PokemonId pikachu = capturePikachu(ASH);

        verifyRejected(evolvePokemon.execute(command(pikachu, "gyarados", null)), "INVALID_EVOLUTION");
    }

    @Test
    void rejectsABoxedPokemonWithoutAskingTheCatalog() {
        PokemonId magikarp = capture(ASH, "magikarp", "swift-swim", "splash");
        new MovePokemon(trainers, pokemon, unitOfWork, POLICY).execute(ASH, magikarp, new Destination.Box()).block();
        catalog.requestedSpecies().clear();

        verifyRejected(evolvePokemon.execute(command(magikarp, "gyarados", null)), "NOT_IN_TEAM");

        assertThat(catalog.requestedSpecies()).isEmpty();
    }

    @Test
    void rejectsAPokemonMovedToTheBoxWhileTheCatalogAnswered() {
        PokemonId magikarp = capture(ASH, "magikarp", "swift-swim", "splash");
        MovePokemon movePokemon = new MovePokemon(trainers, pokemon, unitOfWork, POLICY);
        UnitOfWork precededByAMove = new UnitOfWork() {
            @Override
            public <T> Mono<T> execute(Supplier<Mono<T>> work) {
                return movePokemon.execute(ASH, magikarp, new Destination.Box()).then(unitOfWork.execute(work));
            }
        };
        EvolvePokemon raced = new EvolvePokemon(trainers, pokemon, catalog, precededByAMove);

        verifyRejected(raced.execute(command(magikarp, "gyarados", null)), "NOT_IN_TEAM");

        assertThat(pokemon.findById(magikarp).block().species().name()).isEqualTo("magikarp");
    }

    @Test
    void failsForAnUnknownPokemon() {
        StepVerifier.create(evolvePokemon.execute(command(PokemonId.random(), "gyarados", null)))
                .verifyError(PokemonNotFoundException.class);
    }

    @Test
    void propagatesCatalogFailures() {
        PokemonId magikarp = capture(ASH, "magikarp", "swift-swim", "splash");
        catalog.makeUnavailable("gyarados");

        StepVerifier.create(evolvePokemon.execute(command(magikarp, "gyarados", null)))
                .verifyError(CatalogUnavailableException.class);
    }

    private EvolvePokemon.Command command(PokemonId pokemon, String target, String ability) {
        return new EvolvePokemon.Command(ASH, pokemon, target, ability);
    }

    private void verifyRejected(Mono<StoredPokemon> evolution, String code) {
        StepVerifier.create(evolution)
                .verifyErrorSatisfies(error -> assertThat(error)
                        .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.code()).isEqualTo(code)));
    }
}
