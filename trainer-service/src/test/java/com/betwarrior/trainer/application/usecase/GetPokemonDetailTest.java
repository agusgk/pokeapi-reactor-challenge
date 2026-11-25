package com.betwarrior.trainer.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.betwarrior.trainer.domain.exception.PokemonNotFoundException;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.Location;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

class GetPokemonDetailTest extends UseCaseTestSupport {

    private final GetPokemonDetail getPokemonDetail = new GetPokemonDetail(trainers, pokemon);

    @Test
    void returnsTheSpecimenAndWhereItLives() {
        PokemonId id = capturePikachu(ASH);

        StepVerifier.create(getPokemonDetail.execute(ASH, id))
                .assertNext(stored -> {
                    assertThat(stored.pokemon().id()).isEqualTo(id);
                    assertThat(stored.location()).isEqualTo(Location.team(1));
                })
                .verifyComplete();
    }

    @Test
    void doesNotRevealPokemonOfOtherTrainers() {
        PokemonId id = capturePikachu(ASH);
        capturePikachu(MISTY);

        StepVerifier.create(getPokemonDetail.execute(MISTY, id)).verifyError(PokemonNotFoundException.class);
    }

    @Test
    void failsForAnUnknownTrainer() {
        StepVerifier.create(getPokemonDetail.execute(ASH, PokemonId.random()))
                .verifyError(PokemonNotFoundException.class);
    }
}
