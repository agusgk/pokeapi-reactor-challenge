package com.betwarrior.trainer.infrastructure.pokeapi;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("trainer.pokeapi")
public record PokeApiProperties(@Valid @NotNull Cache cache, @Valid @NotNull Resilience resilience) {

    public record Cache(@NotNull Duration ttl, @Positive long maxSize) {
    }

    public record Resilience(@NotNull Duration timeout, @PositiveOrZero int maxRetries, @NotNull Duration backoff) {
    }
}
