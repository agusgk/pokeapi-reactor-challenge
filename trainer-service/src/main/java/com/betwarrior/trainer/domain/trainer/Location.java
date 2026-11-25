package com.betwarrior.trainer.domain.trainer;

public sealed interface Location {

    record Team(int slot) implements Location {
    }

    record Box() implements Location {
    }

    static Location team(int slot) {
        return new Team(slot);
    }

    static Location box() {
        return new Box();
    }
}
