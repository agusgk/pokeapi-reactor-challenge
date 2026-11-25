package com.betwarrior.trainer.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import okhttp3.mockwebserver.MockResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec;

class EvolutionApiTest extends ApiTestSupport {

    @Test
    void magikarpEvolvesIntoGyarados() {
        String magikarp = captured(specimen("magikarp", "swift-swim", "FEMALE", "splash", "tackle"));

        evolve(magikarp, Map.of("targetSpecies", "gyarados")).expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(magikarp)
                .jsonPath("$.species.name").isEqualTo("gyarados")
                .jsonPath("$.ability.name").isEqualTo("intimidate")
                .jsonPath("$.gender").isEqualTo("FEMALE")
                .jsonPath("$.shiny").isEqualTo(true)
                .jsonPath("$.individualValues.hp").isEqualTo(31)
                .jsonPath("$.effortValues.speed").isEqualTo(252)
                .jsonPath("$.moves.length()").isEqualTo(2)
                .jsonPath("$.heldItem").isEqualTo("leftovers")
                .jsonPath("$.origin.location").isEqualTo("viridian-forest")
                .jsonPath("$.location.slot").isEqualTo(1);

        get("/pokemon/" + magikarp).expectBody().jsonPath("$.species.name").isEqualTo("gyarados");
    }

    @Test
    void eeveeFollowsTheRequestedBranch() {
        String eevee = captured(specimen("eevee", "adaptability", "MALE", "tackle"));

        evolve(eevee, Map.of("targetSpecies", "Vaporeon")).expectStatus().isOk()
                .expectBody()
                .jsonPath("$.species.name").isEqualTo("vaporeon")
                .jsonPath("$.ability.name").isEqualTo("water-absorb");
    }

    @Test
    void theAbilityCanBeChosen() {
        String magikarp = captured(specimen("magikarp", "swift-swim", "FEMALE", "splash"));

        evolve(magikarp, Map.of("targetSpecies", "gyarados", "ability", "moxie")).expectStatus().isOk()
                .expectBody().jsonPath("$.ability.hidden").isEqualTo(true);
    }

    @Test
    void anInvalidAbilityIsUnprocessable() {
        String magikarp = captured(specimen("magikarp", "swift-swim", "FEMALE", "splash"));

        expectProblem(evolve(magikarp, Map.of("targetSpecies", "gyarados", "ability", "static")), 422,
                "ABILITY_NOT_ALLOWED");
    }

    @Test
    void anInvalidEvolutionIsUnprocessable() {
        String magikarp = captured(specimen("magikarp", "swift-swim", "FEMALE", "splash"));

        expectProblem(evolve(magikarp, Map.of("targetSpecies", "vaporeon")), 422, "INVALID_EVOLUTION");
    }

    @Test
    void anEvolutionThatContradictsTheGenderIsUnprocessable() {
        String kirlia = captured(specimen("kirlia", "synchronize", "FEMALE", "confusion"));

        expectProblem(evolve(kirlia, Map.of("targetSpecies", "gallade")), 422, "GENDER_NOT_ALLOWED");
    }

    @Test
    void onlyTeamMembersEvolve() {
        String magikarp = captured(specimen("magikarp", "swift-swim", "FEMALE", "splash"));
        move(magikarp, Map.of("location", "BOX"));

        expectProblem(evolve(magikarp, Map.of("targetSpecies", "gyarados")), 422, "NOT_IN_TEAM");
    }

    @Test
    void anUnknownPokemonIsNotFound() {
        expectProblem(evolve(UUID.randomUUID().toString(), Map.of("targetSpecies", "gyarados")), 404,
                "POKEMON_NOT_FOUND");
    }

    @Test
    void theTargetIsRequired() {
        expectProblem(evolve(UUID.randomUUID().toString(), Map.of()), 400, "MALFORMED_REQUEST");
    }

    @Test
    void isUnavailableWhenPokeApiDoesNotRespond() {
        String magikarp = captured(specimen("magikarp", "swift-swim", "FEMALE", "splash"));
        POKE_API.failEverythingWith(new MockResponse().setResponseCode(500));

        expectProblem(evolve(magikarp, Map.of("targetSpecies", "gyarados")), 503, "CATALOG_UNAVAILABLE");
    }

    @Test
    void concurrentEvolutionsOfTheSameSpecimenAreAppliedOnce() {
        String magikarp = captured(specimen("magikarp", "swift-swim", "FEMALE", "splash"));

        List<CompletableFuture<Integer>> evolutions = List.of(evolveAsync(magikarp), evolveAsync(magikarp));

        assertThat(evolutions).extracting(CompletableFuture::join).containsExactlyInAnyOrder(200, 422);
    }

    private CompletableFuture<Integer> evolveAsync(String pokemonId) {
        return CompletableFuture.supplyAsync(() -> evolve(pokemonId, Map.of("targetSpecies", "gyarados"))
                .returnResult(Void.class).getStatus().value());
    }

    private ResponseSpec evolve(String pokemonId, Map<String, Object> request) {
        return http.post().uri("/api/v1/trainers/{id}/pokemon/{pokemon}/evolutions", trainerId, pokemonId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange();
    }
}
