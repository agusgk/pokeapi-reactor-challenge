package com.betwarrior.trainer.infrastructure.web.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;

import java.util.Map;
import java.util.UUID;
import okhttp3.mockwebserver.MockResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StorageApiTest extends ApiTestSupport {

    private static final Map<String, Object> TO_BOX = Map.of("location", "BOX");
    private static final Map<String, Object> TO_TEAM = Map.of("location", "TEAM");

    @Test
    void theTeamCombinesSpecimensWithTheirSpecies() {
        String pikachu = captured(pikachu());
        String magikarp = captured(specimen("magikarp", "swift-swim", "FEMALE", "splash"));

        get("/team").expectStatus().isOk()
                .expectBody()
                .jsonPath("$.degraded").isEqualTo(false)
                .jsonPath("$.members.length()").isEqualTo(2)
                .jsonPath("$.members[0].slot").isEqualTo(1)
                .jsonPath("$.members[0].pokemon.id").isEqualTo(pikachu)
                .jsonPath("$.members[0].species.types[0]").isEqualTo("electric")
                .jsonPath("$.members[0].species.baseStats.speed").isEqualTo(90)
                .jsonPath("$.members[0].species.sprite").value(sprite ->
                        assertThat((String) sprite).endsWith("/shiny/25.png"))
                .jsonPath("$.members[0].stats.hp").isEqualTo(49)
                .jsonPath("$.members[1].slot").isEqualTo(2)
                .jsonPath("$.members[1].pokemon.id").isEqualTo(magikarp);
    }

    @Test
    void theTeamDegradesWhenPokeApiFails() {
        captured(pikachu());
        POKE_API.failEverythingWith(new MockResponse().setResponseCode(503));

        get("/team").expectStatus().isOk()
                .expectBody()
                .jsonPath("$.degraded").isEqualTo(true)
                .jsonPath("$.members[0].pokemon.species.name").isEqualTo("pikachu")
                .jsonPath("$.members[0].species").value(nullValue())
                .jsonPath("$.members[0].stats").value(nullValue());
    }

    @Test
    void theTeamDegradesWhenPokeApiSendsIncompleteData() {
        captured(pikachu());
        POKE_API.respondOnce("/pokemon-species/pikachu", new MockResponse()
                .addHeader("Content-Type", "application/json")
                .setBody("{\"id\": 25, \"name\": \"pikachu\"}"));

        get("/team").expectStatus().isOk().expectBody().jsonPath("$.degraded").isEqualTo(true);
    }

    @Test
    void aNewTrainerHasAnEmptyTeamAndBox() {
        get("/team").expectStatus().isOk().expectBody().jsonPath("$.members").isEmpty();
        get("/box").expectStatus().isOk().expectBody()
                .jsonPath("$.items").isEmpty()
                .jsonPath("$.totalItems").isEqualTo(0);
    }

    @Test
    void theBoxIsPaged() {
        captured(pikachu());
        captured(pikachu());
        captured(pikachu());
        String last = captured(pikachu());

        get("/box?page=1&size=1").expectStatus().isOk()
                .expectBody()
                .jsonPath("$.items.length()").isEqualTo(1)
                .jsonPath("$.items[0].id").isEqualTo(last)
                .jsonPath("$.items[0].location.type").isEqualTo("BOX")
                .jsonPath("$.page").isEqualTo(1)
                .jsonPath("$.size").isEqualTo(1)
                .jsonPath("$.totalItems").isEqualTo(2)
                .jsonPath("$.totalPages").isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "page=x"})
    void rejectsInvalidPages(String query) {
        expectProblem(get("/box?" + query), 400, "MALFORMED_REQUEST");
        get("/box?" + query).expectBody().jsonPath("$.errors[0].field").isEqualTo(query.split("=")[0]);
    }

    @Test
    void parameterMessagesAreInEnglish() {
        get("/box?size=0").expectBody()
                .jsonPath("$.detail").isEqualTo("The request has invalid parameters")
                .jsonPath("$.errors[0].message").isEqualTo("must be greater than or equal to 1");
    }

    @Test
    void movesToTheBoxAndBackToAChosenSlot() {
        String pokemon = captured(pikachu());

        move(pokemon, TO_BOX).expectStatus().isOk()
                .expectBody().jsonPath("$.location.type").isEqualTo("BOX");
        get("/team").expectBody().jsonPath("$.members").isEmpty();

        move(pokemon, Map.of("location", "TEAM", "slot", 2)).expectStatus().isOk()
                .expectBody().jsonPath("$.location.slot").isEqualTo(2);
    }

    @Test
    void movesToTheFirstFreeSlotByDefault() {
        String pokemon = captured(pikachu());
        move(pokemon, TO_BOX);

        move(pokemon, TO_TEAM).expectStatus().isOk()
                .expectBody().jsonPath("$.location.slot").isEqualTo(1);
    }

    @Test
    void anOccupiedSlotIsAConflict() {
        captured(pikachu());
        captured(pikachu());
        String boxed = captured(pikachu());

        expectProblem(move(boxed, Map.of("location", "TEAM", "slot", 1)), 409, "SLOT_OCCUPIED");
    }

    @Test
    void aFullTeamIsAConflict() {
        captured(pikachu());
        captured(pikachu());
        String boxed = captured(pikachu());

        expectProblem(move(boxed, TO_TEAM), 409, "TEAM_FULL");
    }

    @Test
    void aFullBoxIsAConflict() {
        String inTeam = captured(pikachu());
        captured(pikachu());
        captured(pikachu());
        captured(pikachu());

        expectProblem(move(inTeam, TO_BOX), 409, "BOX_FULL");
    }

    @Test
    void aSlotThatDoesNotExistIsUnprocessable() {
        String pokemon = captured(pikachu());

        expectProblem(move(pokemon, Map.of("location", "TEAM", "slot", 3)), 422, "INVALID_SLOT");
    }

    @Test
    void aSlotInTheBoxIsMalformed() {
        String pokemon = captured(pikachu());

        move(pokemon, Map.of("location", "BOX", "slot", 1))
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("MALFORMED_REQUEST")
                .jsonPath("$.errors.length()").isEqualTo(1)
                .jsonPath("$.errors[0].field").isEqualTo("slot")
                .jsonPath("$.errors[0].message").isEqualTo("is only allowed in the team");
    }

    @Test
    void anUnknownLocationIsMalformed() {
        expectProblem(move(UUID.randomUUID().toString(), Map.of("location", "DAYCARE")), 400, "MALFORMED_REQUEST");
        expectProblem(move(UUID.randomUUID().toString(), Map.of()), 400, "MALFORMED_REQUEST");
    }

    @Test
    void anUnknownPokemonIsNotFound() {
        expectProblem(move(UUID.randomUUID().toString(), TO_BOX), 404, "POKEMON_NOT_FOUND");
    }
}
