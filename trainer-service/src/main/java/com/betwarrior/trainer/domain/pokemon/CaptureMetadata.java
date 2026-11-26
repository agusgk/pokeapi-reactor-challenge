package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public record CaptureMetadata(
        TrainerId originalTrainer,
        String pokeball,
        Instant capturedAt,
        Level initialLevel,
        String originLocation) {

    /** Release of the first games: nothing could have been captured before. */
    private static final Instant FIRST_GAMES = Instant.parse("1996-02-27T00:00:00Z");

    public CaptureMetadata {
        Objects.requireNonNull(originalTrainer);
        Objects.requireNonNull(pokeball);
        capturedAt = capturedAt.truncatedTo(ChronoUnit.MICROS);
        Objects.requireNonNull(initialLevel);
        if (originLocation == null || originLocation.isBlank()) {
            throw new RuleViolationException("MISSING_ORIGIN_LOCATION", "error.capture.missing-location");
        }
    }

    public static CaptureMetadata register(TrainerId originalTrainer, Item ball, Instant capturedAt,
            Level initialLevel, String originLocation, Clock clock) {
        if (!ball.pokeball()) {
            throw new RuleViolationException("NOT_A_POKEBALL", "error.capture.not-a-pokeball", ball.name());
        }
        if (capturedAt.isAfter(clock.instant())) {
            throw new RuleViolationException("CAPTURE_IN_THE_FUTURE", "error.capture.in-the-future");
        }
        if (capturedAt.isBefore(FIRST_GAMES)) {
            throw new RuleViolationException("CAPTURE_BEFORE_THE_FIRST_GAMES",
                    "error.capture.before-the-first-games", FIRST_GAMES);
        }
        return new CaptureMetadata(originalTrainer, ball.name(), capturedAt, initialLevel, originLocation);
    }
}
