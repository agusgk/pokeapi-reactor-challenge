package com.betwarrior.trainer.infrastructure.web.dto;

import com.betwarrior.trainer.application.dto.Destination;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@SlotOnlyInTeam
public record MoveRequest(
        @NotNull LocationType location,
        @Schema(nullable = true, description = "First free slot when absent. Only for TEAM") Integer slot) {

    public Destination toDestination() {
        if (location == LocationType.BOX) {
            return new Destination.Box();
        }
        return slot == null ? new Destination.FirstFreeTeamSlot() : new Destination.TeamSlot(slot);
    }
}
