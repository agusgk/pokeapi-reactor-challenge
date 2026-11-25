package com.betwarrior.trainer.infrastructure.web;

import com.betwarrior.trainer.application.usecase.Destination;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

record MoveRequest(
        @NotNull LocationType location,
        @Schema(nullable = true, description = "First free slot when absent. Only for TEAM") Integer slot) {

    @JsonIgnore
    @AssertTrue(message = "slot is only allowed in the team")
    boolean isSlotOnlyForTeam() {
        return slot == null || location == LocationType.TEAM;
    }

    Destination toDestination() {
        if (location == LocationType.BOX) {
            return new Destination.Box();
        }
        return slot == null ? new Destination.FirstFreeTeamSlot() : new Destination.TeamSlot(slot);
    }
}
