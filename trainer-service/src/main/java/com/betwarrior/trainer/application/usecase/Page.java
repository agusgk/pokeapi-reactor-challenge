package com.betwarrior.trainer.application.usecase;

import java.util.List;

public record Page<T>(List<T> items, int number, int size, long totalItems) {

    public int totalPages() {
        return Math.ceilDiv(Math.toIntExact(totalItems), size);
    }
}
