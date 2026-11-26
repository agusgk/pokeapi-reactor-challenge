package com.betwarrior.trainer.infrastructure.web.dto;

import com.betwarrior.trainer.domain.trainer.Location;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record LocationResponse(LocationType type, Integer slot) {

    static LocationResponse from(Location location) {
        return switch (location) {
            case Location.Team(int slot) -> new LocationResponse(LocationType.TEAM, slot);
            case Location.Box() -> new LocationResponse(LocationType.BOX, null);
        };
    }
}
