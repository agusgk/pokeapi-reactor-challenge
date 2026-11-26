package com.betwarrior.trainer.infrastructure.web.dto;

import com.betwarrior.trainer.application.dto.Destination;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public record MoveRequest(
        @NotNull LocationType location,
        @Schema(nullable = true, description = "First free slot when absent. Only for TEAM") Integer slot) {

    @JsonIgnore
    @AssertTrue(message = "{validation.slot-only-in-team}")
    boolean isSlotOnlyForTeam() {
        return slot == null || location == LocationType.TEAM;
    }

    public Destination toDestination() {
        if (location == LocationType.BOX) {
            return new Destination.Box();
        }
        return slot == null ? new Destination.FirstFreeTeamSlot() : new Destination.TeamSlot(slot);
    }
}
