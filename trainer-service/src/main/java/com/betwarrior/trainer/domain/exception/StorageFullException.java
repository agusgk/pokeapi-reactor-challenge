package com.betwarrior.trainer.domain.exception;

public class StorageFullException extends StorageConflictException {

    private StorageFullException(String code, String message) {
        super(code, message);
    }

    public static StorageFullException team() {
        return new StorageFullException("TEAM_FULL", "The active team has no free slots");
    }

    public static StorageFullException box() {
        return new StorageFullException("BOX_FULL", "The box is full");
    }

    public static StorageFullException teamAndBox() {
        return new StorageFullException("STORAGE_FULL", "Both the active team and the box are full");
    }
}
