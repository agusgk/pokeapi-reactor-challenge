package com.betwarrior.trainer.infrastructure.web.controller;

import com.betwarrior.trainer.infrastructure.PostgresContainerConfiguration;
import com.betwarrior.trainer.infrastructure.pokeapi.PokeApiStub;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
    "trainer.team.max-size=2",
    "trainer.box.max-size=2",
    "trainer.pokeapi.cache.ttl=0s",
    "trainer.pokeapi.resilience.timeout=500ms",
    "trainer.pokeapi.resilience.max-retries=1",
    "trainer.pokeapi.resilience.backoff=10ms"})
@Import(PostgresContainerConfiguration.class)
public abstract class ApiTestSupport {

    static final PokeApiStub POKE_API = new PokeApiStub();

    @Autowired
    WebTestClient http;

    final UUID trainerId = UUID.randomUUID();

    @DynamicPropertySource
    static void pokeApi(DynamicPropertyRegistry registry) {
        registry.add("skaro.pokeapi.base-uri", POKE_API::baseUri);
    }

    @BeforeEach
    void resetPokeApi() {
        POKE_API.reset();
    }

    ResponseSpec capture(Map<String, Object> request) {
        return http.post().uri("/api/v1/trainers/{id}/pokemon", trainerId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange();
    }

    String captured(Map<String, Object> request) {
        Map<?, ?> body = capture(request).expectStatus().isCreated()
                .expectBody(Map.class).returnResult().getResponseBody();
        return (String) body.get("id");
    }

    ResponseSpec move(String pokemonId, Map<String, Object> request) {
        return http.put().uri("/api/v1/trainers/{id}/pokemon/{pokemon}/location", trainerId, pokemonId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange();
    }

    ResponseSpec get(String path) {
        return http.get().uri("/api/v1/trainers/" + trainerId + path).exchange();
    }

    public static void expectProblem(ResponseSpec response, int status, String code) {
        response.expectStatus().isEqualTo(status)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(status)
                .jsonPath("$.title").isNotEmpty()
                .jsonPath("$.detail").isNotEmpty()
                .jsonPath("$.code").isEqualTo(code);
    }

    static Map<String, Object> pikachu() {
        return specimen("pikachu", "static", "MALE", "surf");
    }

    static Map<String, Object> pikachuWith(String field, Object value) {
        Map<String, Object> request = pikachu();
        request.put(field, value);
        return request;
    }

    static Map<String, Object> pikachuWithOrigin(String field, Object value) {
        Map<String, Object> origin = origin();
        origin.put(field, value);
        return pikachuWith("origin", origin);
    }

    static Map<String, Object> specimen(String species, String ability, String gender, String... moves) {
        Map<String, Object> request = new TreeMap<>();
        request.put("species", species);
        request.put("ability", ability);
        request.put("nature", "JOLLY");
        request.put("gender", gender);
        request.put("shiny", true);
        request.put("individualValues", stats(31, 30, 29, 28, 27, 26));
        request.put("effortValues", stats(252, 0, 0, 0, 4, 252));
        request.put("moves", List.of(moves));
        request.put("heldItem", "leftovers");
        request.put("origin", origin());
        return request;
    }

    static Map<String, Object> stats(int hp, int attack, int defense, int specialAttack, int specialDefense,
            int speed) {
        return new TreeMap<>(Map.of("hp", hp, "attack", attack, "defense", defense, "specialAttack", specialAttack,
                "specialDefense", specialDefense, "speed", speed));
    }

    private static Map<String, Object> origin() {
        return new TreeMap<>(Map.of("pokeball", "poke-ball", "capturedAt", "2024-01-01T10:00:00Z", "level", 15,
                "location", "viridian-forest"));
    }
}
