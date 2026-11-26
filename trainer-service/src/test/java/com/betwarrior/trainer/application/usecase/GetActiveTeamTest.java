package com.betwarrior.trainer.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.species.SpeciesFixtures;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;
import com.betwarrior.trainer.application.dto.ActiveTeam;

class GetActiveTeamTest extends UseCaseTestSupport {

    private final GetActiveTeam getActiveTeam = new GetActiveTeam(trainers, pokemon, catalog);

    @Test
    void combinesTheSpecimenWithItsSpeciesOrderedBySlot() {
        PokemonId pikachu = capturePikachu(ASH);
        PokemonId eevee = capture(ASH, "eevee", "run-away", "tackle");

        StepVerifier.create(getActiveTeam.execute(ASH))
                .assertNext(team -> {
                    assertThat(team.degraded()).isFalse();
                    assertThat(team.members()).extracting(ActiveTeam.Member::slot).containsExactly(1, 2);
                    assertThat(team.members()).extracting(m -> m.pokemon().id()).containsExactly(pikachu, eevee);
                    assertThat(team.members().getFirst().species()).contains(SpeciesFixtures.pikachu());
                    assertThat(team.members().getFirst().stats()).isPresent();
                })
                .verifyComplete();
    }

    @Test
    void askingForATeamOfTheSameSpeciesRequestsItOnce() {
        capturePikachu(ASH);
        capturePikachu(ASH);
        catalog.requestedSpecies().clear();

        StepVerifier.create(getActiveTeam.execute(ASH)).expectNextCount(1).verifyComplete();

        assertThat(catalog.requestedSpecies()).containsExactly("pikachu");
    }

    @Test
    void degradesOnlyTheMembersWhoseSpeciesCouldNotBeFetched() {
        capturePikachu(ASH);
        capture(ASH, "eevee", "run-away", "tackle");
        catalog.makeUnavailable("eevee");

        StepVerifier.create(getActiveTeam.execute(ASH))
                .assertNext(team -> {
                    assertThat(team.degraded()).isTrue();
                    assertThat(team.members().get(0).species()).isPresent();
                    assertThat(team.members().get(1).species()).isEmpty();
                    assertThat(team.members().get(1).stats()).isEmpty();
                })
                .verifyComplete();
    }

    @Test
    void anUnknownTrainerHasAnEmptyTeam() {
        StepVerifier.create(getActiveTeam.execute(ASH))
                .assertNext(team -> {
                    assertThat(team.members()).isEmpty();
                    assertThat(team.degraded()).isFalse();
                })
                .verifyComplete();
    }
}
