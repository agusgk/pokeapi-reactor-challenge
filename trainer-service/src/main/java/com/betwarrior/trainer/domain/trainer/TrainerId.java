package com.betwarrior.trainer.domain.trainer;

import java.util.Objects;
import java.util.UUID;

public record TrainerId(UUID value) {

    public TrainerId {
        Objects.requireNonNull(value);
    }
}
