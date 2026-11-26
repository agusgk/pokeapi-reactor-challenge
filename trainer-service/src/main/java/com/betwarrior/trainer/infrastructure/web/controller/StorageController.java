package com.betwarrior.trainer.infrastructure.web.controller;

import com.betwarrior.trainer.application.usecase.GetActiveTeam;
import com.betwarrior.trainer.application.usecase.GetBox;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import com.betwarrior.trainer.infrastructure.web.dto.BoxResponse;
import com.betwarrior.trainer.infrastructure.web.dto.TeamResponse;
import com.betwarrior.trainer.infrastructure.web.openapi.Problem;

@RestController
@RequestMapping("/api/v1/trainers/{trainerId}")
public class StorageController {

    private static final int MAX_PAGE_SIZE = 100;

    private final GetActiveTeam getActiveTeam;
    private final GetBox getBox;

    StorageController(GetActiveTeam getActiveTeam, GetBox getBox) {
        this.getActiveTeam = getActiveTeam;
        this.getBox = getBox;
    }

    @Operation(summary = "Active team ordered by slot, combined with the data of each species")
    @GetMapping("/team")
    Mono<TeamResponse> team(@PathVariable UUID trainerId) {
        return getActiveTeam.execute(new TrainerId(trainerId)).map(TeamResponse::from);
    }

    @Operation(summary = "Boxed pokemon in order of arrival")
    @Problem(status = HttpStatus.BAD_REQUEST, when = "The page is invalid")
    @GetMapping("/box")
    Mono<BoxResponse> box(@PathVariable UUID trainerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return getBox.execute(new TrainerId(trainerId), page, size).map(BoxResponse::from);
    }
}
