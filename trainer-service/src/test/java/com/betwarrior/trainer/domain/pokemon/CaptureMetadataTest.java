package com.betwarrior.trainer.domain.pokemon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class CaptureMetadataTest {

    private static final Instant NOW = Instant.parse("2024-05-01T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final TrainerId ASH = new TrainerId(UUID.randomUUID());
    private static final Level LEVEL = new Level(5);

    @Test
    void acceptsACaptureHappeningNow() {
        assertThat(CaptureMetadata.register(ASH, pokeBall(), NOW, LEVEL, "viridian-forest", CLOCK).capturedAt())
                .isEqualTo(NOW);
    }

    @Test
    void rejectsACaptureInTheFuture() {
        assertThatThrownBy(() -> CaptureMetadata.register(ASH, pokeBall(), NOW.plusMillis(1), LEVEL, "x", CLOCK))
                .isInstanceOf(RuleViolationException.class)
                .hasMessageContaining("future");
    }

    @Test
    void rejectsAnItemThatIsNotAPokeball() {
        assertThatThrownBy(() -> CaptureMetadata.register(ASH, new Item("potion", false), NOW, LEVEL, "x", CLOCK))
                .isInstanceOf(RuleViolationException.class)
                .hasMessageContaining("potion");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void rejectsAMissingLocation(String location) {
        assertThatThrownBy(() -> CaptureMetadata.register(ASH, pokeBall(), NOW, LEVEL, location, CLOCK))
                .isInstanceOf(RuleViolationException.class);
    }

    private Item pokeBall() {
        return new Item("poke-ball", true);
    }
}
