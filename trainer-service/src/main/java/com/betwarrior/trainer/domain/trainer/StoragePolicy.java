package com.betwarrior.trainer.domain.trainer;

public record StoragePolicy(int maxTeamSize, int maxBoxSize) {

    public StoragePolicy {
        if (maxTeamSize < 1 || maxBoxSize < 1) {
            throw new IllegalArgumentException("Storage limits must be positive");
        }
    }
}
