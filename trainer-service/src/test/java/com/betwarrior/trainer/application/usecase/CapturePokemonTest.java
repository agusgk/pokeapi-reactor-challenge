package com.betwarrior.trainer.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.betwarrior.trainer.application.exception.CatalogUnavailableException;
import com.betwarrior.trainer.domain.exception.DomainException;
import com.betwarrior.trainer.domain.exception.StorageFullException;
import com.betwarrior.trainer.domain.trainer.Location;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

class CapturePokemonTest extends UseCaseTestSupport {

    @Test
    void theFirstCaptureRegistersTheTrainerAndFillsTheFirstSlot() {
        StepVerifier.create(capturePokemon.execute(command(ASH, "pikachu", "static", "surf")))
                .assertNext(stored -> {
                    assertThat(stored.location()).isEqualTo(Location.team(1));
                    assertThat(stored.pokemon().species().name()).isEqualTo("pikachu");
                    assertThat(stored.pokemon().origin().originalTrainer()).isEqualTo(ASH);
                })
                .verifyComplete();

        assertThat(trainers.findById(ASH).block().team()).hasSize(1);
        assertThat(pokemon.size()).isOne();
    }

    @Test
    void theNextCapturesGoToTheBoxOnceTheTeamIsFull() {
        capturePikachu(ASH);
        capturePikachu(ASH);

        StepVerifier.create(capturePokemon.execute(command(ASH, "pikachu", "static", "surf")))
                .assertNext(stored -> assertThat(stored.location()).isEqualTo(Location.box()))
                .verifyComplete();
    }

    @Test
    void nothingIsStoredWhenThereIsNoSpaceLeft() {
        for (int i = 0; i < POLICY.maxTeamSize() + POLICY.maxBoxSize(); i++) {
            capturePikachu(ASH);
        }

        StepVerifier.create(capturePokemon.execute(command(ASH, "pikachu", "static", "surf")))
                .verifyError(StorageFullException.class);

        assertThat(pokemon.size()).isEqualTo(5);
    }

    @Test
    void trainersDoNotShareStorage() {
        capturePikachu(ASH);

        StepVerifier.create(capturePokemon.execute(command(MISTY, "pikachu", "static", "surf")))
                .assertNext(stored -> assertThat(stored.location()).isEqualTo(Location.team(1)))
                .verifyComplete();
    }

    @Test
    void keepsTheHeldItem() {
        StepVerifier.create(capturePokemon.execute(
                        command(ASH, "pikachu", "static", "surf", "leftovers", "poke-ball", NOW)))
                .assertNext(stored -> assertThat(stored.pokemon().heldItem()).contains("leftovers"))
                .verifyComplete();
    }

    @Test
    void rejectsAnUnknownSpecies() {
        verifyRejected(command(ASH, "agumon", "static", "surf"), "UNKNOWN_SPECIES");
    }

    @Test
    void rejectsAnUnknownHeldItem() {
        verifyRejected(command(ASH, "pikachu", "static", "surf", "digivice", "poke-ball", NOW), "UNKNOWN_ITEM");
    }

    @Test
    void rejectsAnUnknownPokeball() {
        verifyRejected(command(ASH, "pikachu", "static", "surf", null, "digi-ball", NOW), "UNKNOWN_ITEM");
    }

    @Test
    void rejectsAnItemThatIsNotAPokeball() {
        verifyRejected(command(ASH, "pikachu", "static", "surf", null, "leftovers", NOW), "NOT_A_POKEBALL");
    }

    @Test
    void rejectsAFutureCapture() {
        Instant tomorrow = NOW.plusSeconds(86_400);

        verifyRejected(command(ASH, "pikachu", "static", "surf", null, "poke-ball", tomorrow), "CAPTURE_IN_THE_FUTURE");
    }

    @Test
    void propagatesCatalogFailures() {
        catalog.makeUnavailable("pikachu");

        StepVerifier.create(capturePokemon.execute(command(ASH, "pikachu", "static", "surf")))
                .verifyError(CatalogUnavailableException.class);

        assertThat(pokemon.size()).isZero();
    }

    private void verifyRejected(CapturePokemon.Command command, String code) {
        StepVerifier.create(capturePokemon.execute(command))
                .verifyErrorSatisfies(error -> assertThat(error)
                        .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.code()).isEqualTo(code)));
        assertThat(pokemon.size()).isZero();
    }
}
