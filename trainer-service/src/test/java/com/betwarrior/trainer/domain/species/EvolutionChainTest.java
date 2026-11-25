package com.betwarrior.trainer.domain.species;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EvolutionChainTest {

    @ParameterizedTest
    @CsvSource({"bulbasaur,ivysaur", "ivysaur,venusaur"})
    void linearChainsAllowTheNextStage(String from, String to) {
        assertThat(SpeciesFixtures.bulbasaurChain().allowsDirectEvolution(from, to)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"eevee,vaporeon", "eevee,jolteon", "eevee,flareon"})
    void branchedChainsAllowEveryBranch(String from, String to) {
        assertThat(SpeciesFixtures.eeveeChain().allowsDirectEvolution(from, to)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
        "bulbasaur,venusaur",
        "ivysaur,bulbasaur",
        "bulbasaur,bulbasaur",
        "venusaur,ivysaur",
        "bulbasaur,pikachu",
        "pikachu,raichu"})
    void rejectsAnythingThatIsNotTheNextStage(String from, String to) {
        assertThat(SpeciesFixtures.bulbasaurChain().allowsDirectEvolution(from, to)).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"vaporeon,jolteon"})
    void siblingsAreNotEvolutions(String from, String to) {
        assertThat(SpeciesFixtures.eeveeChain().allowsDirectEvolution(from, to)).isFalse();
    }
}
