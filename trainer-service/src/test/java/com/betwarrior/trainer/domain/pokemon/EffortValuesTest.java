package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.betwarrior.trainer.domain.exception.RuleViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class EffortValuesTest {

    @ParameterizedTest
    @EnumSource(Stat.class)
    void acceptsTheMaximumInASingleStat(Stat stat) {
        assertThat(new EffortValues(StatsFixtures.zeroExcept(stat, 252)).of(stat)).isEqualTo(252);
    }

    @ParameterizedTest
    @EnumSource(Stat.class)
    void rejectsAStatAboveTheMaximum(Stat stat) {
        assertThatThrownBy(() -> new EffortValues(StatsFixtures.zeroExcept(stat, 253)))
                .isInstanceOf(RuleViolationException.class)
                .hasMessageContaining(stat.name());
    }

    @ParameterizedTest
    @EnumSource(Stat.class)
    void rejectsANegativeStat(Stat stat) {
        assertThatThrownBy(() -> new EffortValues(StatsFixtures.zeroExcept(stat, -1)))
                .isInstanceOf(RuleViolationException.class);
    }

    @Test
    void acceptsTheMaximumTotal() {
        assertThat(new EffortValues(new Stats(252, 252, 6, 0, 0, 0)).values().total()).isEqualTo(510);
    }

    @Test
    void rejectsATotalAboveTheMaximum() {
        assertThatThrownBy(() -> new EffortValues(new Stats(252, 252, 7, 0, 0, 0)))
                .isInstanceOf(RuleViolationException.class)
                .hasMessageContaining("510");
    }

    @Test
    void anUntrainedPokemonHasNoEffortValues() {
        assertThat(EffortValues.none().values().total()).isZero();
    }
}
