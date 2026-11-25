package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.betwarrior.trainer.domain.exception.RuleViolationException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class IndividualValuesTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 30, 31})
    void acceptsValuesWithinTheGeneticRange(int value) {
        IndividualValues ivs = new IndividualValues(StatsFixtures.allAt(value));

        assertThat(ivs.of(Stat.SPEED)).isEqualTo(value);
    }

    @ParameterizedTest
    @EnumSource(Stat.class)
    void rejectsAnyStatBelowZero(Stat stat) {
        assertThatThrownBy(() -> new IndividualValues(StatsFixtures.zeroExcept(stat, -1)))
                .isInstanceOf(RuleViolationException.class)
                .hasMessageContaining(stat.name());
    }

    @ParameterizedTest
    @EnumSource(Stat.class)
    void rejectsAnyStatAboveThirtyOne(Stat stat) {
        assertThatThrownBy(() -> new IndividualValues(StatsFixtures.zeroExcept(stat, 32)))
                .isInstanceOf(RuleViolationException.class)
                .hasMessageContaining(stat.name());
    }
}
