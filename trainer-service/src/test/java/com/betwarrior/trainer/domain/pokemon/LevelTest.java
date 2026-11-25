package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.betwarrior.trainer.domain.exception.RuleViolationException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LevelTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 50, 100})
    void acceptsLevelsWithinRange(int level) {
        assertThat(new Level(level).value()).isEqualTo(level);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 101})
    void rejectsLevelsOutOfRange(int level) {
        assertThatThrownBy(() -> new Level(level)).isInstanceOf(RuleViolationException.class);
    }
}
