package com.betwarrior.trainer.domain.trainer;

import com.betwarrior.trainer.domain.exception.InvariantViolationException;

public record StoragePolicy(int maxTeamSize, int maxBoxSize) {

    public StoragePolicy {
        if (maxTeamSize < 1 || maxBoxSize < 1) {
            throw new InvariantViolationException("error.invariant.storage-limits", maxTeamSize, maxBoxSize);
        }
    }
}
