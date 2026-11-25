package com.betwarrior.trainer.infrastructure.web;

import com.betwarrior.trainer.application.usecase.GetActiveTeam;
import com.betwarrior.trainer.application.usecase.GetBox;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/trainers/{trainerId}")
class StorageController {

    private static final int MAX_PAGE_SIZE = 100;

    private final GetActiveTeam getActiveTeam;
    private final GetBox getBox;

    StorageController(GetActiveTeam getActiveTeam, GetBox getBox) {
        this.getActiveTeam = getActiveTeam;
        this.getBox = getBox;
    }

    @GetMapping("/team")
    Mono<TeamResponse> team(@PathVariable UUID trainerId) {
        return getActiveTeam.execute(new TrainerId(trainerId)).map(TeamResponse::from);
    }

    @GetMapping("/box")
    Mono<BoxResponse> box(@PathVariable UUID trainerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return getBox.execute(new TrainerId(trainerId), page, size).map(BoxResponse::from);
    }
}
