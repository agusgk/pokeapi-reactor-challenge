package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public record CaptureMetadata(
        TrainerId originalTrainer,
        String pokeball,
        Instant capturedAt,
        Level initialLevel,
        String originLocation) {

    public CaptureMetadata {
        Objects.requireNonNull(originalTrainer);
        Objects.requireNonNull(pokeball);
        Objects.requireNonNull(capturedAt);
        Objects.requireNonNull(initialLevel);
        if (originLocation == null || originLocation.isBlank()) {
            throw new RuleViolationException("MISSING_ORIGIN_LOCATION", "The origin location is required");
        }
    }

    public static CaptureMetadata register(TrainerId originalTrainer, Item ball, Instant capturedAt,
            Level initialLevel, String originLocation, Clock clock) {
        if (!ball.pokeball()) {
            throw new RuleViolationException("NOT_A_POKEBALL", "%s is not a pokeball".formatted(ball.name()));
        }
        if (capturedAt.isAfter(clock.instant())) {
            throw new RuleViolationException("CAPTURE_IN_THE_FUTURE", "The capture date cannot be in the future");
        }
        return new CaptureMetadata(originalTrainer, ball.name(), capturedAt, initialLevel, originLocation);
    }
}
