package com.betwarrior.trainer.infrastructure.web.controller;

import com.betwarrior.trainer.application.usecase.CapturePokemon;
import com.betwarrior.trainer.application.usecase.EvolvePokemon;
import com.betwarrior.trainer.application.usecase.GetPokemonDetail;
import com.betwarrior.trainer.application.usecase.MovePokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import com.betwarrior.trainer.domain.pokemon.Genetics;
import com.betwarrior.trainer.infrastructure.web.dto.CaptureRequest;
import com.betwarrior.trainer.infrastructure.web.dto.EvolutionRequest;
import com.betwarrior.trainer.infrastructure.web.dto.MoveRequest;
import com.betwarrior.trainer.infrastructure.web.dto.PokemonResponse;
import com.betwarrior.trainer.infrastructure.web.openapi.Problem;

@RestController
@RequestMapping("/api/v1/trainers/{trainerId}/pokemon")
public class PokemonController {

    private final CapturePokemon capturePokemon;
    private final GetPokemonDetail getPokemonDetail;
    private final MovePokemon movePokemon;
    private final EvolvePokemon evolvePokemon;

    PokemonController(CapturePokemon capturePokemon, GetPokemonDetail getPokemonDetail, MovePokemon movePokemon,
            EvolvePokemon evolvePokemon) {
        this.capturePokemon = capturePokemon;
        this.getPokemonDetail = getPokemonDetail;
        this.movePokemon = movePokemon;
        this.evolvePokemon = evolvePokemon;
    }

    @Operation(summary = "Captures a pokemon into the team if it has room, otherwise into the box")
    @ApiResponse(responseCode = "201", description = "Captured")
    @Problem(status = HttpStatus.BAD_REQUEST, when = "The request is malformed")
    @Problem(status = HttpStatus.UNPROCESSABLE_ENTITY, when = "A domain rule is broken")
    @Problem(status = HttpStatus.CONFLICT, when = "There is no space left")
    @Problem(status = HttpStatus.SERVICE_UNAVAILABLE, when = "PokeAPI is not available")
    @PostMapping
    Mono<ResponseEntity<PokemonResponse>> capture(@PathVariable UUID trainerId,
            @Valid @RequestBody CaptureRequest request) {
        return capturePokemon.execute(request.toCommand(new TrainerId(trainerId)))
                .map(PokemonResponse::from)
                .map(pokemon -> ResponseEntity.created(uriOf(trainerId, pokemon)).body(pokemon));
    }

    @Operation(summary = "Genetics, origin and location of a pokemon")
    @Problem(status = HttpStatus.NOT_FOUND, when = "The trainer does not own the pokemon")
    @GetMapping("/{pokemonId}")
    Mono<PokemonResponse> detail(@PathVariable UUID trainerId, @PathVariable UUID pokemonId) {
        return getPokemonDetail.execute(new TrainerId(trainerId), new PokemonId(pokemonId))
                .map(PokemonResponse::from);
    }

    @Operation(summary = "Moves a pokemon between the team and the box")
    @Problem(status = HttpStatus.BAD_REQUEST, when = "The request is malformed")
    @Problem(status = HttpStatus.NOT_FOUND, when = "The trainer does not own the pokemon")
    @Problem(status = HttpStatus.UNPROCESSABLE_ENTITY, when = "The slot does not exist")
    @Problem(status = HttpStatus.CONFLICT, when = "There is no space left or the slot is occupied")
    @PutMapping("/{pokemonId}/location")
    Mono<PokemonResponse> move(@PathVariable UUID trainerId, @PathVariable UUID pokemonId,
            @Valid @RequestBody MoveRequest request) {
        return movePokemon.execute(new TrainerId(trainerId), new PokemonId(pokemonId), request.toDestination())
                .map(PokemonResponse::from);
    }

    @Operation(summary = "Evolves a pokemon of the team keeping its slot")
    @Problem(status = HttpStatus.BAD_REQUEST, when = "The request is malformed")
    @Problem(status = HttpStatus.NOT_FOUND, when = "The trainer does not own the pokemon")
    @Problem(status = HttpStatus.UNPROCESSABLE_ENTITY, when = "The evolution is not valid")
    @Problem(status = HttpStatus.CONFLICT, when = "The trainer was modified concurrently")
    @Problem(status = HttpStatus.SERVICE_UNAVAILABLE, when = "PokeAPI is not available")
    @PostMapping("/{pokemonId}/evolutions")
    Mono<PokemonResponse> evolve(@PathVariable UUID trainerId, @PathVariable UUID pokemonId,
            @Valid @RequestBody EvolutionRequest request) {
        return evolvePokemon.execute(request.toCommand(new TrainerId(trainerId), new PokemonId(pokemonId)))
                .map(PokemonResponse::from);
    }

    private static URI uriOf(UUID trainerId, PokemonResponse pokemon) {
        return URI.create("/api/v1/trainers/%s/pokemon/%s".formatted(trainerId, pokemon.id()));
    }
}
