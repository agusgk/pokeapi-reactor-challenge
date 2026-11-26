package com.betwarrior.trainer.infrastructure.persistence.transaction;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("trainer.concurrency")
public record ConcurrencyProperties(@PositiveOrZero int maxRetries, @NotNull Duration backoff, @NotNull Duration maxBackoff) {
}
