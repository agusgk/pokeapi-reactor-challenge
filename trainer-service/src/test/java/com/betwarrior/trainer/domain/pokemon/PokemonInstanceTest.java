package com.betwarrior.trainer.domain.pokemon;

import static com.betwarrior.trainer.domain.pokemon.PokemonFixtures.captured;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.eevee;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.eeveeChain;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.gallade;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.gyarados;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.kirlia;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.kirliaChain;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.magikarp;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.magikarpChain;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.pikachu;
import static com.betwarrior.trainer.domain.species.SpeciesFixtures.vaporeon;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.betwarrior.trainer.domain.exception.RuleViolationException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PokemonInstanceTest {

    @Nested
    class Capture {

        @Test
        void startsAtTheLevelItWasCaughtAt() {
            assertThat(captured(pikachu(), "static", Gender.MALE, "surf").level()).isEqualTo(new Level(15));
        }

        @Test
        void rejectsAnAbilityOfAnotherSpecies() {
            assertThatThrownBy(() -> captured(pikachu(), "swift-swim", Gender.MALE, "surf"))
                    .isInstanceOf(RuleViolationException.class)
                    .hasMessageContaining("swift-swim");
        }

        @Test
        void rejectsAGenderTheSpeciesDoesNotHave() {
            assertThatThrownBy(() -> captured(pikachu(), "static", Gender.GENDERLESS, "surf"))
                    .isInstanceOf(RuleViolationException.class)
                    .hasMessageContaining("GENDERLESS");
        }

        @Test
        void rejectsMovesTheSpeciesCannotLearn() {
            assertThatThrownBy(() -> captured(pikachu(), "static", Gender.MALE, "surf", "fly"))
                    .isInstanceOf(RuleViolationException.class)
                    .hasMessageContaining("fly");
        }

        @Test
        void twoSpecimensWithTheSameTraitsAreDifferent() {
            assertThat(captured(pikachu(), "static", Gender.MALE, "surf"))
                    .isNotEqualTo(captured(pikachu(), "static", Gender.MALE, "surf"));
        }
    }

    @Nested
    class Evolution {

        private final PokemonInstance magikarp = captured(magikarp(), "swift-swim", Gender.FEMALE, "splash", "tackle");

        @Test
        void changesSpeciesAndAbility() {
            PokemonInstance evolved = magikarp.evolveTo(gyarados(), magikarpChain());

            assertThat(evolved.species()).isEqualTo(new SpeciesRef(130, "gyarados"));
            assertThat(evolved.ability().name()).isEqualTo("intimidate");
        }

        @Test
        void preservesEverythingElse() {
            PokemonInstance evolved = magikarp.evolveTo(gyarados(), magikarpChain());

            assertThat(evolved)
                    .usingRecursiveComparison()
                    .ignoringFields("species", "ability")
                    .isEqualTo(magikarp);
        }

        @Test
        void keepsTheHiddenAbilitySlot() {
            PokemonInstance hidden = captured(magikarp(), "rattled", Gender.MALE, "splash");

            assertThat(hidden.evolveTo(gyarados(), magikarpChain()).ability().name()).isEqualTo("moxie");
        }

        @Test
        void takesTheFirstAbilityWhenTheSlotDoesNotExistInTheNewSpecies() {
            PokemonInstance secondAbility = captured(eevee(), "adaptability", Gender.MALE, "tackle");

            assertThat(secondAbility.evolveTo(vaporeon(), eeveeChain()).ability().name()).isEqualTo("water-absorb");
        }

        @Test
        void acceptsAnExplicitAbilityOfTheNewSpecies() {
            assertThat(magikarp.evolveTo(gyarados(), magikarpChain(), "moxie").ability().name()).isEqualTo("moxie");
        }

        @Test
        void rejectsAnExplicitAbilityTheNewSpeciesDoesNotHave() {
            assertThatThrownBy(() -> magikarp.evolveTo(gyarados(), magikarpChain(), "swift-swim"))
                    .isInstanceOf(RuleViolationException.class);
        }

        @Test
        void rejectsASpeciesOutsideItsChain() {
            assertThatThrownBy(() -> magikarp.evolveTo(vaporeon(), magikarpChain()))
                    .isInstanceOf(RuleViolationException.class)
                    .hasMessageContaining("vaporeon");
        }

        @Test
        void rejectsASpeciesThatCannotHaveItsGender() {
            PokemonInstance female = captured(kirlia(), "synchronize", Gender.FEMALE, "confusion");

            assertThatThrownBy(() -> female.evolveTo(gallade(), kirliaChain()))
                    .isInstanceOf(RuleViolationException.class)
                    .hasMessageContaining("FEMALE");
        }
    }

    @Nested
    class ActualStats {

        @Test
        void followTheOfficialFormula() {
            Stats garchompBase = new Stats(108, 130, 95, 80, 85, 102);
            Stats garchompIvs = new Stats(24, 12, 30, 16, 23, 5);
            Stats garchompEvs = new Stats(74, 190, 91, 48, 84, 23);

            Stats actual = StatFormula.calculate(garchompBase, new IndividualValues(garchompIvs),
                    new EffortValues(garchompEvs), new Level(78), Nature.ADAMANT);

            assertThat(actual).isEqualTo(new Stats(289, 278, 193, 135, 171, 171));
        }

        @Test
        void aSpeciesWithOneBaseHpAlwaysHasOneHp() {
            Stats shedinjaBase = new Stats(1, 90, 45, 30, 30, 40);

            Stats actual = StatFormula.calculate(shedinjaBase, new IndividualValues(StatsFixtures.allAt(31)),
                    new EffortValues(StatsFixtures.zeroExcept(Stat.HP, 252)), new Level(100), Nature.HARDY);

            assertThat(actual.hp()).isOne();
        }

        @Test
        void usesTheTraitsOfTheSpecimen() {
            PokemonInstance pikachu = captured(pikachu(), "static", Gender.MALE, "surf");

            assertThat(pikachu.statsWith(pikachu().baseStats())).isEqualTo(new Stats(49, 26, 21, 21, 24, 49));
        }
    }
}
