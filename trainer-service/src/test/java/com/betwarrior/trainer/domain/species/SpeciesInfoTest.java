package com.betwarrior.trainer.domain.species;

import com.betwarrior.trainer.domain.exception.InvariantViolationException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.Stats;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SpeciesInfoTest {

    @ParameterizedTest(name = "genderRate {0} allows {1}: {2}")
    @CsvSource({
        "-1, GENDERLESS, true", "-1, MALE, false", "-1, FEMALE, false",
        "0, MALE, true", "0, FEMALE, false", "0, GENDERLESS, false",
        "1, MALE, true", "1, FEMALE, true", "1, GENDERLESS, false",
        "7, MALE, true", "7, FEMALE, true", "7, GENDERLESS, false",
        "8, FEMALE, true", "8, MALE, false", "8, GENDERLESS, false"})
    void genderRateDefinesTheAllowedGenders(int rate, Gender gender, boolean allowed) {
        assertThat(new GenderRate(rate).allows(gender)).isEqualTo(allowed);
    }

    @ParameterizedTest
    @ValueSource(ints = {-2, 9})
    void genderRateIsBounded(int rate) {
        assertThatThrownBy(() -> new GenderRate(rate)).isInstanceOf(InvariantViolationException.class)
                .hasMessage("Unknown gender rate: " + rate);
    }

    @Test
    void findsAnAbilityByName() {
        assertThat(SpeciesFixtures.pikachu().abilityNamed("lightning-rod"))
                .isEqualTo(new AbilitySlot(3, "lightning-rod", true));
    }

    @Test
    void rejectsAnAbilityTheSpeciesCannotHave() {
        assertThatThrownBy(() -> SpeciesFixtures.pikachu().abilityNamed("levitate"))
                .isInstanceOf(RuleViolationException.class)
                .hasMessageContaining("levitate");
    }

    @Test
    void anAbilityKeepsItsSlotWhenTheSpeciesHasIt() {
        assertThat(SpeciesFixtures.gyarados().abilityInSlotOrFirst(3).name()).isEqualTo("moxie");
    }

    @Test
    void anAbilityFallsBackToTheFirstOneWhenTheSlotIsMissing() {
        assertThat(SpeciesFixtures.vaporeon().abilityInSlotOrFirst(2).name()).isEqualTo("water-absorb");
    }

    @Test
    void choosesTheSpriteForShinies() {
        Sprites sprites = new Sprites("normal.png", "shiny.png");

        assertThat(sprites.forShiny(true)).isEqualTo("shiny.png");
        assertThat(sprites.forShiny(false)).isEqualTo("normal.png");
    }

    @Test
    void aShinyWithoutSpriteFallsBackToTheNormalOne() {
        assertThat(new Sprites("normal.png", null).forShiny(true)).isEqualTo("normal.png");
    }

    @Test
    void everySpeciesHasAnAbility() {
        assertThatThrownBy(() -> new SpeciesInfo(1, "x", List.of(), new Stats(1, 1, 1, 1, 1, 1), List.of(), Set.of(),
                new GenderRate(0), new Sprites(null, null), null)).isInstanceOf(InvariantViolationException.class);
    }
}
