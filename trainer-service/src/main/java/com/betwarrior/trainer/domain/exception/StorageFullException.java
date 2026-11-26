package com.betwarrior.trainer.domain.exception;

public class StorageFullException extends StorageConflictException {

    private StorageFullException(String code, String messageKey) {
        super(code, messageKey);
    }

    public static StorageFullException team() {
        return new StorageFullException("TEAM_FULL", "error.storage.team-full");
    }

    public static StorageFullException box() {
        return new StorageFullException("BOX_FULL", "error.storage.box-full");
    }

    public static StorageFullException teamAndBox() {
        return new StorageFullException("STORAGE_FULL", "error.storage.full");
    }
}
