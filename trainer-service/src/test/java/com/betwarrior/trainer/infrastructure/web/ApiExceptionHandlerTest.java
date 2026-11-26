package com.betwarrior.trainer.infrastructure.web;

import com.betwarrior.trainer.application.port.out.ConcurrentUpdateException;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

class ApiExceptionHandlerTest {

    private final WebTestClient http = WebTestClient.bindToController(new FailingController())
            .controllerAdvice(new ApiExceptionHandler(messages()))
            .build();

    @Test
    void persistentCollisionsAreAConflict() {
        ApiTestSupport.expectProblem(http.get().uri("/collision").exchange(), 409, "CONCURRENT_UPDATE");
    }

    @Test
    void unexpectedErrorsDoNotRevealInternals() {
        http.get().uri("/bug").exchange()
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath("$.code").isEqualTo("UNEXPECTED_ERROR")
                .jsonPath("$.detail").isEqualTo("An unexpected error occurred");
    }

    private static MessageSource messages() {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setFallbackToSystemLocale(false);
        return messages;
    }

    @RestController
    static class FailingController {

        @GetMapping("/collision")
        Mono<Void> collision() {
            return Mono.error(new ConcurrentUpdateException(new IllegalStateException()));
        }

        @GetMapping("/bug")
        Mono<Void> bug() {
            return Mono.error(new IllegalStateException("password=secret"));
        }
    }
}
