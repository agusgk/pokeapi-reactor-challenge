package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.betwarrior.trainer.domain.exception.RuleViolationException;
import java.util.List;
import org.junit.jupiter.api.Test;

class MoveSetTest {

    @Test
    void acceptsOneMove() {
        assertThat(new MoveSet(List.of("tackle")).names()).containsExactly("tackle");
    }

    @Test
    void acceptsFourMovesInOrder() {
        assertThat(new MoveSet(List.of("a", "b", "c", "d")).names()).containsExactly("a", "b", "c", "d");
    }

    @Test
    void rejectsAnEmptySet() {
        assertThatThrownBy(() -> new MoveSet(List.of())).isInstanceOf(RuleViolationException.class);
    }

    @Test
    void rejectsFiveMoves() {
        assertThatThrownBy(() -> new MoveSet(List.of("a", "b", "c", "d", "e")))
                .isInstanceOf(RuleViolationException.class);
    }

    @Test
    void rejectsRepeatedMoves() {
        assertThatThrownBy(() -> new MoveSet(List.of("tackle", "tackle")))
                .isInstanceOf(RuleViolationException.class)
                .hasMessageContaining("repeated");
    }
}
