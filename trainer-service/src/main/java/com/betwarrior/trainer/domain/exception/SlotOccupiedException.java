package com.betwarrior.trainer.domain.exception;

public class SlotOccupiedException extends StorageConflictException {

    public SlotOccupiedException(int slot) {
        super("SLOT_OCCUPIED", "Team slot %d is already occupied".formatted(slot));
    }
}
