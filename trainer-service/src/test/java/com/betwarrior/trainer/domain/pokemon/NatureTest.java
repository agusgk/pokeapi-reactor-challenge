package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class NatureTest {

    @Test
    void thereAreTwentyFiveNatures() {
        assertThat(Nature.values()).hasSize(25);
    }

    @ParameterizedTest
    @EnumSource(names = {"HARDY", "DOCILE", "SERIOUS", "BASHFUL", "QUIRKY"})
    void neutralNaturesDoNotModifyAnyStat(Nature nature) {
        assertThat(EnumSet.allOf(Stat.class)).allSatisfy(stat -> assertThat(nature.percentageFor(stat)).isEqualTo(100));
    }

    @ParameterizedTest
    @CsvSource({
        "ADAMANT, ATTACK, SPECIAL_ATTACK",
        "TIMID, SPEED, ATTACK",
        "BOLD, DEFENSE, ATTACK",
        "CALM, SPECIAL_DEFENSE, ATTACK",
        "MODEST, SPECIAL_ATTACK, ATTACK",
        "RELAXED, DEFENSE, SPEED"})
    void nonNeutralNaturesRaiseOneStatAndLowerAnother(Nature nature, Stat raised, Stat lowered) {
        assertThat(nature.percentageFor(raised)).isEqualTo(110);
        assertThat(nature.percentageFor(lowered)).isEqualTo(90);
        assertThat(EnumSet.complementOf(EnumSet.of(raised, lowered)))
                .allSatisfy(stat -> assertThat(nature.percentageFor(stat)).isEqualTo(100));
    }

    @Test
    void everyCombinationOfNonHpStatsIsCoveredOnce() {
        Map<String, Long> combinations = Arrays.stream(Nature.values())
                .filter(nature -> nature.raised() != nature.lowered())
                .collect(Collectors.groupingBy(n -> n.raised() + ">" + n.lowered(), Collectors.counting()));

        assertThat(combinations).hasSize(20).allSatisfy((combination, count) -> assertThat(count).isOne());
    }

    @Test
    void hpIsNeverAffected() {
        assertThat(Nature.values()).allSatisfy(nature -> assertThat(nature.percentageFor(Stat.HP)).isEqualTo(100));
    }
}
