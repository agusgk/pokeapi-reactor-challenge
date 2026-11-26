package com.betwarrior.trainer.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.betwarrior.trainer.domain.exception.PokemonNotFoundException;
import com.betwarrior.trainer.domain.exception.SlotOccupiedException;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.Location;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import com.betwarrior.trainer.application.dto.Destination;
import com.betwarrior.trainer.application.dto.StoredPokemon;

class MovePokemonTest extends UseCaseTestSupport {

    private final MovePokemon movePokemon = new MovePokemon(trainers, pokemon, unitOfWork, POLICY);

    @Test
    void sendsATeamMemberToTheBoxLeavingTheTeamEmpty() {
        PokemonId id = capturePikachu(ASH);

        verifyMovedTo(Location.box(), movePokemon.execute(ASH, id, new Destination.Box()));

        assertThat(trainers.findById(ASH).block().team()).isEmpty();
    }

    @Test
    void bringsAPokemonToTheFirstFreeSlot() {
        PokemonId id = boxedPikachu();

        verifyMovedTo(Location.team(1), movePokemon.execute(ASH, id, new Destination.FirstFreeTeamSlot()));
    }

    @Test
    void bringsAPokemonToAGivenSlot() {
        PokemonId id = boxedPikachu();

        verifyMovedTo(Location.team(2), movePokemon.execute(ASH, id, new Destination.TeamSlot(2)));
        assertThat(trainers.findById(ASH).block().locationOf(id)).isEqualTo(Location.team(2));
    }

    @Test
    void anOccupiedSlotLeavesThePokemonWhereItWas() {
        PokemonId boxed = boxedPikachu();
        capturePikachu(ASH);

        StepVerifier.create(movePokemon.execute(ASH, boxed, new Destination.TeamSlot(1)))
                .verifyError(SlotOccupiedException.class);

        assertThat(trainers.findById(ASH).block().locationOf(boxed)).isEqualTo(Location.box());
    }

    @Test
    void failsForAnUnknownTrainer() {
        StepVerifier.create(movePokemon.execute(MISTY, PokemonId.random(), new Destination.Box()))
                .verifyError(PokemonNotFoundException.class);
    }

    private PokemonId boxedPikachu() {
        PokemonId id = capturePikachu(ASH);
        movePokemon.execute(ASH, id, new Destination.Box()).block();
        return id;
    }

    private void verifyMovedTo(Location location, Mono<StoredPokemon> move) {
        StepVerifier.create(move)
                .assertNext(stored -> assertThat(stored.location()).isEqualTo(location))
                .verifyComplete();
    }
}
