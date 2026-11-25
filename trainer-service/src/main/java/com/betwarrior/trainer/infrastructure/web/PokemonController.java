package com.betwarrior.trainer.infrastructure.web;

import com.betwarrior.trainer.application.usecase.CapturePokemon;
import com.betwarrior.trainer.application.usecase.EvolvePokemon;
import com.betwarrior.trainer.application.usecase.GetPokemonDetail;
import com.betwarrior.trainer.application.usecase.MovePokemon;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/trainers/{trainerId}/pokemon")
class PokemonController {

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

    @PostMapping
    Mono<ResponseEntity<PokemonResponse>> capture(@PathVariable UUID trainerId,
            @Valid @RequestBody CaptureRequest request) {
        return capturePokemon.execute(request.toCommand(new TrainerId(trainerId)))
                .map(PokemonResponse::from)
                .map(pokemon -> ResponseEntity.created(uriOf(trainerId, pokemon)).body(pokemon));
    }

    @GetMapping("/{pokemonId}")
    Mono<PokemonResponse> detail(@PathVariable UUID trainerId, @PathVariable UUID pokemonId) {
        return getPokemonDetail.execute(new TrainerId(trainerId), new PokemonId(pokemonId))
                .map(PokemonResponse::from);
    }

    @PutMapping("/{pokemonId}/location")
    Mono<PokemonResponse> move(@PathVariable UUID trainerId, @PathVariable UUID pokemonId,
            @Valid @RequestBody MoveRequest request) {
        return movePokemon.execute(new TrainerId(trainerId), new PokemonId(pokemonId), request.toDestination())
                .map(PokemonResponse::from);
    }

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
