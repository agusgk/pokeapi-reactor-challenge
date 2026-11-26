package com.betwarrior.trainer.infrastructure.web.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec;
import com.betwarrior.trainer.domain.trainer.Location;

class CaptureApiTest extends ApiTestSupport {

    @Test
    void capturesAPokemonIntoTheFirstTeamSlot() {
        capture(pikachu())
                .expectStatus().isCreated()
                .expectHeader().valueMatches(HttpHeaders.LOCATION, "/api/v1/trainers/" + trainerId + "/pokemon/.+")
                .expectBody()
                .jsonPath("$.id").isNotEmpty()
                .jsonPath("$.species.id").isEqualTo(25)
                .jsonPath("$.species.name").isEqualTo("pikachu")
                .jsonPath("$.ability.name").isEqualTo("static")
                .jsonPath("$.ability.hidden").isEqualTo(false)
                .jsonPath("$.nature").isEqualTo("JOLLY")
                .jsonPath("$.gender").isEqualTo("MALE")
                .jsonPath("$.shiny").isEqualTo(true)
                .jsonPath("$.level").isEqualTo(15)
                .jsonPath("$.individualValues.specialAttack").isEqualTo(28)
                .jsonPath("$.effortValues.hp").isEqualTo(252)
                .jsonPath("$.moves[0]").isEqualTo("surf")
                .jsonPath("$.heldItem").isEqualTo("leftovers")
                .jsonPath("$.origin.originalTrainerId").isEqualTo(trainerId.toString())
                .jsonPath("$.origin.pokeball").isEqualTo("poke-ball")
                .jsonPath("$.origin.capturedAt").isEqualTo("2024-01-01T10:00:00Z")
                .jsonPath("$.origin.level").isEqualTo(15)
                .jsonPath("$.origin.location").isEqualTo("viridian-forest")
                .jsonPath("$.location.type").isEqualTo("TEAM")
                .jsonPath("$.location.slot").isEqualTo(1);
    }

    @Test
    void theLocationHeaderLeadsToTheDetail() {
        String location = capture(pikachu()).returnResult(Void.class).getResponseHeaders().getFirst("Location");

        http.get().uri(location).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.species.name").isEqualTo("pikachu")
                .jsonPath("$.location.slot").isEqualTo(1);
    }

    @Test
    void goesToTheBoxWhenTheTeamIsFull() {
        captured(pikachu());
        captured(pikachu());

        capture(pikachu())
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.location.type").isEqualTo("BOX")
                .jsonPath("$.location.slot").doesNotExist();
    }

    @Test
    void isAConflictWhenThereIsNoSpaceLeft() {
        for (int i = 0; i < 4; i++) {
            captured(pikachu());
        }

        expectProblem(capture(pikachu()), 409, "STORAGE_FULL");
    }

    @Test
    void acceptsTheSpeciesIdAndRelaxedCasing() {
        Map<String, Object> request = pikachuWith("species", 25);
        request.put("ability", "Static");
        request.put("nature", "jolly");
        request.put("moves", List.of("Surf"));

        capture(request).expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.species.name").isEqualTo("pikachu")
                .jsonPath("$.moves[0]").isEqualTo("surf");
    }

    @Test
    void effortValuesHeldItemAndShinyAreOptional() {
        Map<String, Object> request = pikachu();
        request.keySet().removeAll(List.of("effortValues", "heldItem", "shiny"));

        capture(request).expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.effortValues.hp").isEqualTo(0)
                .jsonPath("$.shiny").isEqualTo(false)
                .jsonPath("$.heldItem").doesNotExist();
    }

    static Stream<Arguments> ruleViolations() {
        return Stream.of(
                Arguments.of(pikachuWith("individualValues", stats(32, 0, 0, 0, 0, 0)), "INVALID_INDIVIDUAL_VALUES"),
                Arguments.of(pikachuWith("effortValues", stats(252, 252, 7, 0, 0, 0)), "INVALID_EFFORT_VALUES"),
                Arguments.of(pikachuWith("effortValues", stats(253, 0, 0, 0, 0, 0)), "INVALID_EFFORT_VALUES"),
                Arguments.of(pikachuWith("species", "agumon"), "UNKNOWN_SPECIES"),
                Arguments.of(pikachuWith("ability", "levitate"), "ABILITY_NOT_ALLOWED"),
                Arguments.of(pikachuWith("gender", "GENDERLESS"), "GENDER_NOT_ALLOWED"),
                Arguments.of(pikachuWith("moves", List.of("hydro-cannon")), "MOVE_NOT_LEARNABLE"),
                Arguments.of(pikachuWith("moves", List.of("surf", "surf")), "INVALID_MOVES"),
                Arguments.of(pikachuWith("moves", List.of()), "INVALID_MOVES"),
                Arguments.of(pikachuWith("moves", List.of("a", "b", "c", "d", "e")), "INVALID_MOVES"),
                Arguments.of(pikachuWith("heldItem", "digivice"), "UNKNOWN_ITEM"),
                Arguments.of(pikachuWithOrigin("pokeball", "digi-ball"), "UNKNOWN_ITEM"),
                Arguments.of(pikachuWithOrigin("pokeball", "potion"), "NOT_A_POKEBALL"),
                Arguments.of(pikachuWithOrigin("level", 101), "INVALID_LEVEL"),
                Arguments.of(pikachuWithOrigin("capturedAt", Instant.now().plus(1, ChronoUnit.DAYS).toString()),
                        "CAPTURE_IN_THE_FUTURE"),
                Arguments.of(pikachuWithOrigin("capturedAt", "-9999-01-01T00:00:00Z"), "CAPTURE_BEFORE_THE_FIRST_GAMES"),
                Arguments.of(specimen("gallade", "steadfast", "FEMALE", "confusion"), "GENDER_NOT_ALLOWED"),
                Arguments.of(specimen("ditto", "limber", "MALE", "transform"), "GENDER_NOT_ALLOWED"));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("ruleViolations")
    void aBrokenRuleIsUnprocessable(Map<String, Object> request, String code) {
        expectProblem(capture(request), 422, code);
    }

    static Stream<Arguments> malformedRequests() {
        Map<String, Object> incompleteStats = stats(1, 1, 1, 1, 1, 1);
        incompleteStats.remove("speed");
        return Stream.of(
                Arguments.of("species", pikachuWith("species", null)),
                Arguments.of("species", pikachuWith("species", " ")),
                Arguments.of("species", pikachuWith("species", "../berry/1")),
                Arguments.of("ability", pikachuWith("ability", null)),
                Arguments.of("nature", pikachuWith("nature", null)),
                Arguments.of("gender", pikachuWith("gender", null)),
                Arguments.of("moves", pikachuWith("moves", null)),
                Arguments.of("heldItem", pikachuWith("heldItem", "not a slug")),
                Arguments.of("individualValues", pikachuWith("individualValues", null)),
                Arguments.of("individualValues.speed", pikachuWith("individualValues", incompleteStats)),
                Arguments.of("origin", pikachuWith("origin", null)),
                Arguments.of("origin.pokeball", pikachuWithOrigin("pokeball", "")),
                Arguments.of("origin.capturedAt", pikachuWithOrigin("capturedAt", null)),
                Arguments.of("origin.level", pikachuWithOrigin("level", null)),
                Arguments.of("origin.location", pikachuWithOrigin("location", "")),
                Arguments.of("origin.location", pikachuWithOrigin("location", "x".repeat(101))),
                Arguments.of("origin.location", pikachuWithOrigin("location", "a\u0000b")),
                Arguments.of("origin.location", pikachuWithOrigin("location", "a\nb")),
                Arguments.of("nature", pikachuWith("nature", "FURIOUS")),
                Arguments.of("gender", pikachuWith("gender", 0)),
                Arguments.of("individualValues.hp", pikachuWith("individualValues", fractionalStats())),
                Arguments.of("origin.level", pikachuWithOrigin("level", "five")),
                Arguments.of("origin.capturedAt", pikachuWithOrigin("capturedAt", "yesterday")),
                Arguments.of("moves[1]", pikachuWith("moves", List.of("surf", List.of()))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("malformedRequests")
    void reportsTheMalformedFields(String field, Map<String, Object> request) {
        capture(request)
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo("MALFORMED_REQUEST")
                .jsonPath("$.errors[?(@.field == '" + field + "')]").exists();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "{\"nature\":\"FURIOUS\"}", "[]", ""})
    void unreadableBodiesAreBadRequests(String body) {
        expectProblem(postRaw(body), 400, "MALFORMED_REQUEST");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "[]", ""})
    void anUnreadableBodyBlamesNoField(String body) {
        postRaw(body).expectBody().jsonPath("$.errors").doesNotExist();
    }

    private ResponseSpec postRaw(String body) {
        return http.post().uri("/api/v1/trainers/{id}/pokemon", trainerId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange();
    }

    @Test
    void validationMessagesAreInEnglishWhateverTheLanguage() {
        http.post().uri("/api/v1/trainers/{id}/pokemon", trainerId)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.ACCEPT_LANGUAGE, "es-AR")
                .bodyValue(pikachuWith("species", null))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.detail").isEqualTo("The request has invalid fields")
                .jsonPath("$.errors[0].message").isEqualTo("must not be null");
    }

    @Test
    void theDetailOfABrokenRuleNamesWhatWasWrong() {
        capture(pikachuWith("ability", "levitate")).expectBody()
                .jsonPath("$.detail").isEqualTo("pikachu cannot have the ability levitate");
    }

    @Test
    void errorsSolvedByTheFrameworkAlsoUseTheMessages() {
        http.patch().uri("/api/v1/trainers/{id}/pokemon", trainerId).exchange()
                .expectStatus().isEqualTo(405)
                .expectBody().jsonPath("$.detail").isEqualTo("The method PATCH is not allowed here");
        http.post().uri("/api/v1/trainers/{id}/pokemon", trainerId)
                .contentType(MediaType.TEXT_PLAIN)
                .bodyValue("pikachu")
                .exchange()
                .expectStatus().isEqualTo(415)
                .expectBody().jsonPath("$.detail").isEqualTo("The content type text/plain is not supported");
        http.get().uri("/api/v1/nothing").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("There is nothing at this path");
        http.post().uri("/api/v1/trainers/{id}/pokemon", trainerId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"species\": \"" + "a".repeat(300_000) + "\"}")
                .exchange()
                .expectStatus().isEqualTo(413)
                .expectBody().jsonPath("$.detail").isEqualTo("The request body is too large");
    }

    @Test
    void namesTheAcceptedValuesOfAnInvalidEnum() {
        capture(pikachuWith("nature", "FURIOUS")).expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors[0].message").value(message -> assertThat((String) message)
                        .contains("HARDY").contains("QUIRKY"));
    }

    static Map<String, Object> fractionalStats() {
        Map<String, Object> fractionalStats = stats(0, 1, 1, 1, 1, 1);
        fractionalStats.put("hp", 31.9);
        return fractionalStats;
    }

    static Stream<Map<String, Object>> silentlyCoercibleRequests() {
        return Stream.of(
                pikachuWith("individualValues", fractionalStats()),
                pikachuWithOrigin("level", 5.5),
                pikachuWith("nature", 3),
                pikachuWith("gender", 0));
    }

    @ParameterizedTest
    @MethodSource("silentlyCoercibleRequests")
    void valuesOfTheWrongTypeAreNotCoerced(Map<String, Object> request) {
        expectProblem(capture(request), 400, "MALFORMED_REQUEST");
    }

    @Test
    void theTrainerIdMustBeAUuid() {
        expectProblem(http.get().uri("/api/v1/trainers/ash/team").exchange(), 400, "MALFORMED_REQUEST");
    }

    @Test
    void isUnavailableWhenPokeApiDoesNotRespond() {
        POKE_API.fail("/pokemon-species/pikachu", 500);

        capture(pikachu()).expectHeader().exists(HttpHeaders.RETRY_AFTER);
        expectProblem(capture(pikachu()), 503, "CATALOG_UNAVAILABLE");
    }

    @Test
    void invalidValuesAreRejectedWithoutCallingPokeApi() {
        capture(pikachuWith("individualValues", stats(32, 0, 0, 0, 0, 0))).expectStatus().isEqualTo(422);

        assertThat(POKE_API.requestsTo("/pokemon-species/pikachu")).isZero();
    }

    @Test
    void anUnknownPokemonIsNotFound() {
        expectProblem(get("/pokemon/" + UUID.randomUUID()), 404, "POKEMON_NOT_FOUND");
    }

    @Test
    void theOwnerIsTheOnlyOneWhoSeesAPokemon() {
        String pokemon = captured(pikachu());

        expectProblem(http.get().uri("/api/v1/trainers/{id}/pokemon/{p}", UUID.randomUUID(), pokemon).exchange(),
                404, "POKEMON_NOT_FOUND");
    }

    @Test
    void anUnknownRouteIsAProblemToo() {
        http.get().uri("/api/v1/nothing").exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void unknownFieldsAreIgnored() {
        Map<String, Object> request = new HashMap<>(pikachu());
        request.put("somethingElse", 1);

        capture(request).expectStatus().isCreated();
    }
}
