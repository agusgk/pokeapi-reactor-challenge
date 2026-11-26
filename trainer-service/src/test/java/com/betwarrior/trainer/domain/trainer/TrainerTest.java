package com.betwarrior.trainer.domain.trainer;

import com.betwarrior.trainer.domain.exception.InvariantViolationException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.betwarrior.trainer.domain.exception.PokemonNotFoundException;
import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.exception.SlotOccupiedException;
import com.betwarrior.trainer.domain.exception.StorageFullException;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TrainerTest {

    private static final StoragePolicy POLICY = new StoragePolicy(3, 2);

    private final Trainer trainer = Trainer.register(new TrainerId(UUID.randomUUID()));

    @Nested
    class Capture {

        @Test
        void fillsTeamSlotsInOrder() {
            assertThat(capture(PokemonId.random())).isEqualTo(Location.team(1));
            assertThat(capture(PokemonId.random())).isEqualTo(Location.team(2));
            assertThat(capture(PokemonId.random())).isEqualTo(Location.team(3));
        }

        @Test
        void goesToTheBoxWhenTheTeamIsFull() {
            fillTeam();

            assertThat(capture(PokemonId.random())).isEqualTo(Location.box());
        }

        @Test
        void takesTheFirstFreeSlotWhenThereIsAGap() {
            capture(PokemonId.random());
            PokemonId second = PokemonId.random();
            capture(second);
            capture(PokemonId.random());
            trainer.moveToBox(second, POLICY);

            assertThat(capture(PokemonId.random())).isEqualTo(Location.team(2));
        }

        @Test
        void failsWhenTeamAndBoxAreFull() {
            fillTeam();
            fillBox();

            assertThatThrownBy(() -> capture(PokemonId.random())).isInstanceOf(StorageFullException.class);
        }

        @Test
        void aFailedCaptureDoesNotChangeTheStorage() {
            fillTeam();
            fillBox();
            PokemonId rejected = PokemonId.random();

            assertThatThrownBy(() -> capture(rejected)).isInstanceOf(StorageFullException.class);

            assertThat(trainer.owns(rejected)).isFalse();
            assertThat(trainer.team()).hasSize(3);
        }

        @Test
        void aSpecimenCannotBeCapturedTwice() {
            PokemonId id = PokemonId.random();
            capture(id);

            assertThatThrownBy(() -> capture(id)).isInstanceOf(InvariantViolationException.class)
                    .hasMessage("Pokemon " + id.value() + " was already captured");
        }
    }

    @Nested
    class MoveToBox {

        @Test
        void releasesTheTeamSlot() {
            PokemonId id = PokemonId.random();
            capture(id);

            assertThat(trainer.moveToBox(id, POLICY)).isEqualTo(Location.box());
            assertThat(trainer.team()).isEmpty();
        }

        @Test
        void isIdempotent() {
            PokemonId id = PokemonId.random();
            capture(id);
            trainer.moveToBox(id, POLICY);

            assertThat(trainer.moveToBox(id, POLICY)).isEqualTo(Location.box());
        }

        @Test
        void isIdempotentEvenWhenTheBoxIsFull() {
            fillTeam();
            PokemonId boxed = PokemonId.random();
            capture(boxed);
            capture(PokemonId.random());

            assertThat(trainer.moveToBox(boxed, POLICY)).isEqualTo(Location.box());
        }

        @Test
        void failsWhenTheBoxIsFull() {
            PokemonId id = PokemonId.random();
            capture(id);
            fillTeam();
            fillBox();

            assertThatThrownBy(() -> trainer.moveToBox(id, POLICY)).isInstanceOf(StorageFullException.class);
            assertThat(trainer.locationOf(id)).isEqualTo(Location.team(1));
        }

        @Test
        void failsForAPokemonOfAnotherTrainer() {
            assertThatThrownBy(() -> trainer.moveToBox(PokemonId.random(), POLICY))
                    .isInstanceOf(PokemonNotFoundException.class);
        }
    }

    @Nested
    class MoveToTeam {

        @Test
        void takesTheFirstFreeSlotByDefault() {
            PokemonId id = captureInBox();

            assertThat(trainer.moveToTeam(id, POLICY)).isEqualTo(Location.team(1));
        }

        @Test
        void takesTheRequestedSlot() {
            PokemonId id = captureInBox();

            assertThat(trainer.moveToTeam(id, 3, POLICY)).isEqualTo(Location.team(3));
        }

        @Test
        void failsWhenTheSlotIsOccupied() {
            PokemonId boxed = captureInBox();
            capture(PokemonId.random());

            assertThatThrownBy(() -> trainer.moveToTeam(boxed, 1, POLICY)).isInstanceOf(SlotOccupiedException.class);
            assertThat(trainer.locationOf(boxed)).isEqualTo(Location.box());
        }

        @Test
        void failsWhenTheTeamIsFull() {
            PokemonId boxed = captureInBox();
            fillTeam();

            assertThatThrownBy(() -> trainer.moveToTeam(boxed, POLICY)).isInstanceOf(StorageFullException.class);
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, 0, 4})
        void failsWhenTheSlotDoesNotExist(int slot) {
            PokemonId boxed = captureInBox();

            assertThatThrownBy(() -> trainer.moveToTeam(boxed, slot, POLICY))
                    .isInstanceOf(RuleViolationException.class);
        }

        @Test
        void movesBetweenTeamSlots() {
            PokemonId id = PokemonId.random();
            capture(id);

            trainer.moveToTeam(id, 3, POLICY);

            assertThat(trainer.team()).containsOnlyKeys(3).containsValue(id);
        }

        @Test
        void isIdempotent() {
            PokemonId id = PokemonId.random();
            capture(id);
            fillTeam();

            assertThat(trainer.moveToTeam(id, 1, POLICY)).isEqualTo(Location.team(1));
            assertThat(trainer.moveToTeam(id, POLICY)).isEqualTo(Location.team(1));
        }
    }

    @Nested
    class TeamMembership {

        @Test
        void acceptsTeamMembers() {
            PokemonId id = PokemonId.random();
            capture(id);

            trainer.requireInTeam(id);
        }

        @Test
        void rejectsBoxedPokemon() {
            PokemonId id = captureInBox();

            assertThatThrownBy(() -> trainer.requireInTeam(id)).isInstanceOf(RuleViolationException.class);
        }

        @Test
        void rejectsPokemonOfAnotherTrainer() {
            assertThatThrownBy(() -> trainer.requireInTeam(PokemonId.random()))
                    .isInstanceOf(PokemonNotFoundException.class);
        }

        @Test
        void theTeamIsOrderedBySlot() {
            PokemonId first = PokemonId.random();
            PokemonId second = PokemonId.random();
            capture(first);
            capture(second);
            trainer.moveToTeam(first, 3, POLICY);

            assertThat(trainer.team().values()).containsExactly(second, first);
        }
    }

    @Nested
    class LoweredTeamLimit {

        private static final StoragePolicy LOWERED = new StoragePolicy(2, 2);

        @Test
        void aCaptureGoesToTheBoxEvenWhenALowSlotIsFree() {
            fillTeam();
            releaseSlotOne();

            assertThat(trainer.capture(PokemonId.random(), LOWERED)).isEqualTo(Location.box());
        }

        @Test
        void aBoxedPokemonCannotEnterAFullTeam() {
            fillTeam();
            PokemonId boxed = releaseSlotOne();

            assertThatThrownBy(() -> trainer.moveToTeam(boxed, LOWERED)).isInstanceOf(StorageFullException.class);
            assertThatThrownBy(() -> trainer.moveToTeam(boxed, 1, LOWERED)).isInstanceOf(StorageFullException.class);
        }

        @Test
        void teamMembersCanStillBeReordered() {
            fillTeam();
            releaseSlotOne();
            PokemonId last = trainer.team().get(3);

            assertThat(trainer.moveToTeam(last, 1, LOWERED)).isEqualTo(Location.team(1));
        }

        private PokemonId releaseSlotOne() {
            PokemonId released = trainer.team().get(1);
            trainer.moveToBox(released, POLICY);
            return released;
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0})
    void limitsMustBePositive(int limit) {
        assertThatThrownBy(() -> new StoragePolicy(limit, 1)).isInstanceOf(InvariantViolationException.class);
        assertThatThrownBy(() -> new StoragePolicy(1, limit)).isInstanceOf(InvariantViolationException.class);
    }

    private Location capture(PokemonId id) {
        return trainer.capture(id, POLICY);
    }

    private PokemonId captureInBox() {
        PokemonId id = PokemonId.random();
        capture(id);
        trainer.moveToBox(id, POLICY);
        return id;
    }

    private void fillTeam() {
        while (trainer.team().size() < POLICY.maxTeamSize()) {
            capture(PokemonId.random());
        }
    }

    private void fillBox() {
        for (int i = 0; i < POLICY.maxBoxSize(); i++) {
            capture(PokemonId.random());
        }
    }
}
