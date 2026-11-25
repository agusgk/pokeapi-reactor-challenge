package com.betwarrior.trainer.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

class GetBoxTest extends UseCaseTestSupport {

    private final GetBox getBox = new GetBox(pokemon);

    @Test
    void returnsTheRequestedPage() {
        for (int i = 0; i < 5; i++) {
            capturePikachu(ASH);
        }

        StepVerifier.create(getBox.execute(ASH, 1, 2))
                .assertNext(page -> {
                    assertThat(page.items()).hasSize(1);
                    assertThat(page.totalItems()).isEqualTo(3);
                    assertThat(page.totalPages()).isEqualTo(2);
                })
                .verifyComplete();
    }

    @Test
    void doesNotIncludeTheTeam() {
        capturePikachu(ASH);

        StepVerifier.create(getBox.execute(ASH, 0, 10))
                .assertNext(page -> {
                    assertThat(page.items()).isEmpty();
                    assertThat(page.totalPages()).isZero();
                })
                .verifyComplete();
    }
}
