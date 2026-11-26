package com.betwarrior.trainer.infrastructure.web.controller;

import org.junit.jupiter.api.Test;

class OpenApiTest extends ApiTestSupport {

    private static final String BASE = "/api/v1/trainers/{trainerId}";

    @Test
    void documentsEveryEndpoint() {
        http.get().uri("/v3/api-docs").exchange().expectStatus().isOk()
                .expectBody()
                .jsonPath(path("/pokemon", "post")).exists()
                .jsonPath(path("/pokemon/{pokemonId}", "get")).exists()
                .jsonPath(path("/pokemon/{pokemonId}/location", "put")).exists()
                .jsonPath(path("/pokemon/{pokemonId}/evolutions", "post")).exists()
                .jsonPath(path("/team", "get")).exists()
                .jsonPath(path("/box", "get")).exists();
    }

    @Test
    void documentsTheCaptureResponses() {
        http.get().uri("/v3/api-docs").exchange()
                .expectBody()
                .jsonPath(path("/pokemon", "post") + ".responses.length()").isEqualTo(5)
                .jsonPath(path("/pokemon", "post") + ".responses['201']").exists()
                .jsonPath(path("/pokemon", "post") + ".responses['400']").exists()
                .jsonPath(path("/pokemon", "post") + ".responses['409']").exists()
                .jsonPath(path("/pokemon", "post") + ".responses['422']").exists()
                .jsonPath(path("/pokemon", "post") + ".responses['503']").exists()
                .jsonPath(path("/pokemon", "post") + ".responses['422'].content['application/problem+json']").exists();
    }

    @Test
    void servesTheSwaggerUi() {
        http.get().uri("/swagger-ui.html").exchange().expectStatus().is3xxRedirection();
    }

    private static String path(String path, String method) {
        return "$.paths['" + BASE + path + "']." + method;
    }
}
