package com.betwarrior.trainer.domain.trainer;

import com.betwarrior.trainer.domain.exception.InvariantViolationException;
import com.betwarrior.trainer.domain.exception.PokemonNotFoundException;
import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.exception.SlotOccupiedException;
import com.betwarrior.trainer.domain.exception.StorageFullException;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.IntStream;

/** Aggregate root that owns the storage: it decides where every specimen lives. */
public final class Trainer {

    private final TrainerId id;
    private final Long version;
    private final Map<PokemonId, Location> storage;

    private Trainer(TrainerId id, Long version, Map<PokemonId, Location> storage) {
        this.id = Objects.requireNonNull(id);
        this.version = version;
        this.storage = new HashMap<>(storage);
    }

    public static Trainer register(TrainerId id) {
        return new Trainer(id, null, Map.of());
    }

    public static Trainer restore(TrainerId id, long version, Map<PokemonId, Location> storage) {
        return new Trainer(id, version, storage);
    }

    public Location capture(PokemonId pokemon, StoragePolicy policy) {
        if (owns(pokemon)) {
            throw new InvariantViolationException("error.invariant.already-captured", pokemon.value());
        }
        return store(pokemon, locationForCapture(policy));
    }

    public Location moveToBox(PokemonId pokemon, StoragePolicy policy) {
        if (locationOf(pokemon) instanceof Location.Box current) {
            return current;
        }
        if (boxIsFull(policy)) {
            throw StorageFullException.box();
        }
        return store(pokemon, Location.box());
    }

    public Location moveToTeam(PokemonId pokemon, StoragePolicy policy) {
        if (locationOf(pokemon) instanceof Location.Team current) {
            return current;
        }
        int slot = firstFreeSlot(policy).orElseThrow(StorageFullException::team);
        return store(pokemon, Location.team(slot));
    }

    public Location moveToTeam(PokemonId pokemon, int slot, StoragePolicy policy) {
        Location target = Location.team(slot);
        if (locationOf(pokemon).equals(target)) {
            return target;
        }
        requireExistingSlot(slot, policy);
        if (storage.containsValue(target)) {
            throw new SlotOccupiedException(slot);
        }
        if (isBoxed(pokemon) && teamIsFull(policy)) {
            throw StorageFullException.team();
        }
        return store(pokemon, target);
    }

    public void requireInTeam(PokemonId pokemon) {
        if (isBoxed(pokemon)) {
            throw new RuleViolationException("NOT_IN_TEAM",
                    "error.team.not-a-member", pokemon.value());
        }
    }

    public Location locationOf(PokemonId pokemon) {
        Location location = storage.get(pokemon);
        if (location == null) {
            throw new PokemonNotFoundException(id, pokemon);
        }
        return location;
    }

    public boolean owns(PokemonId pokemon) {
        return storage.containsKey(pokemon);
    }

    public SortedMap<Integer, PokemonId> team() {
        SortedMap<Integer, PokemonId> team = new TreeMap<>();
        storage.forEach((pokemon, location) -> {
            if (location instanceof Location.Team(int slot)) {
                team.put(slot, pokemon);
            }
        });
        return team;
    }

    public TrainerId id() {
        return id;
    }

    /** Null until the trainer is stored for the first time. */
    public Long version() {
        return version;
    }

    public Map<PokemonId, Location> storage() {
        return Collections.unmodifiableMap(storage);
    }

    private Location locationForCapture(StoragePolicy policy) {
        OptionalInt freeSlot = firstFreeSlot(policy);
        if (freeSlot.isPresent()) {
            return Location.team(freeSlot.getAsInt());
        }
        if (boxIsFull(policy)) {
            throw StorageFullException.teamAndBox();
        }
        return Location.box();
    }

    private Location store(PokemonId pokemon, Location location) {
        storage.put(pokemon, location);
        return location;
    }

    private OptionalInt firstFreeSlot(StoragePolicy policy) {
        if (teamIsFull(policy)) {
            return OptionalInt.empty();
        }
        return IntStream.rangeClosed(1, policy.maxTeamSize())
                .filter(slot -> !storage.containsValue(Location.team(slot)))
                .findFirst();
    }

    private boolean isBoxed(PokemonId pokemon) {
        return locationOf(pokemon) instanceof Location.Box;
    }

    /** Not the same as having no free slots: the limit may have been lowered below the slots in use. */
    private boolean teamIsFull(StoragePolicy policy) {
        return team().size() >= policy.maxTeamSize();
    }

    private boolean boxIsFull(StoragePolicy policy) {
        long boxed = storage.values().stream().filter(Location.Box.class::isInstance).count();
        return boxed >= policy.maxBoxSize();
    }

    private void requireExistingSlot(int slot, StoragePolicy policy) {
        if (slot < 1 || slot > policy.maxTeamSize()) {
            throw new RuleViolationException("INVALID_SLOT",
                    "error.slot.out-of-range", policy.maxTeamSize(), slot);
        }
    }
}
