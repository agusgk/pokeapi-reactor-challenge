package com.betwarrior.trainer.infrastructure.config;

import com.betwarrior.trainer.domain.trainer.StoragePolicy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("trainer")
public record StorageProperties(@Valid @NotNull Limit team, @Valid @NotNull Limit box) {

    public record Limit(@Positive int maxSize) {
    }

    StoragePolicy toPolicy() {
        return new StoragePolicy(team.maxSize(), box.maxSize());
    }
}
