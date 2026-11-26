package com.betwarrior.trainer.infrastructure.pokeapi.client;

import com.betwarrior.trainer.domain.exception.ErrorMessages;
import com.betwarrior.trainer.application.exception.CatalogUnavailableException;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;
import skaro.pokeapi.client.PokeApiClient;
import skaro.pokeapi.resource.PokeApiResource;
import com.betwarrior.trainer.infrastructure.config.PokeApiProperties;

/** Adds timeout, retries and error translation to every PokeAPI call. */
public class PokeApiGateway {

    private static final Logger LOG = LoggerFactory.getLogger(PokeApiGateway.class);

    private final PokeApiClient client;
    private final PokeApiProperties.Resilience resilience;

    public PokeApiGateway(PokeApiClient client, PokeApiProperties.Resilience resilience) {
        this.client = client;
        this.resilience = resilience;
    }

    public <T extends PokeApiResource, R> Mono<R> fetch(Class<T> resource, String nameOrId, Function<T, R> mapper) {
        return client.getResource(resource, nameOrId)
                .timeout(resilience.timeout())
                .retryWhen(retryTransientFailures())
                .onErrorResume(WebClientResponseException.NotFound.class, notFound -> Mono.empty())
                .map(mapper)
                .doOnError(failure -> LOG.warn(ErrorMessages.text("log.catalog.fetch-failed", resource.getSimpleName(),
                        nameOrId, failure.toString())))
                .onErrorMap(CatalogUnavailableException::new);
    }

    private Retry retryTransientFailures() {
        return Retry.backoff(resilience.maxRetries(), resilience.backoff())
                .filter(this::isTransient)
                .onRetryExhaustedThrow((retry, signal) -> signal.failure());
    }

    private boolean isTransient(Throwable failure) {
        return failure instanceof TimeoutException
                || failure instanceof WebClientRequestException
                || failure instanceof WebClientResponseException response && isTransient(response);
    }

    private boolean isTransient(WebClientResponseException response) {
        return response.getStatusCode().is5xxServerError()
                || response.getStatusCode().isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS);
    }
}
