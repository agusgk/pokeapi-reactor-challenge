package com.betwarrior.trainer.infrastructure.pokeapi;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import skaro.pokeapi.PokeApiConfigurationProperties;
import skaro.pokeapi.PokeApiReactorBaseConfiguration;
import skaro.pokeapi.PokeApiReactorEndpointConfiguration;
import skaro.pokeapi.client.PokeApiClient;
import skaro.pokeapi.client.ReactiveNonCachingPokeApiClient;
import skaro.pokeapi.client.WebClientEntityFactory;

abstract class PokeApiCatalogTestSupport {

    static final PokeApiProperties PROPERTIES = new PokeApiProperties(
            new PokeApiProperties.Cache(Duration.ofHours(1), 100),
            new PokeApiProperties.Resilience(Duration.ofMillis(500), 2, Duration.ofMillis(10)));

    final PokeApiStub pokeApi = new PokeApiStub();
    final PokeApiGateway gateway = new PokeApiGateway(client(), PROPERTIES.resilience());

    @AfterEach
    void stopServer() throws IOException {
        pokeApi.close();
    }

    private PokeApiClient client() {
        PokeApiConfigurationProperties properties = new PokeApiConfigurationProperties();
        properties.setBaseUri(URI.create(pokeApi.baseUri()));
        PokeApiReactorBaseConfiguration configuration = new PokeApiReactorBaseConfiguration();
        WebClient webClient = configuration.webClient(HttpClient.create(), configuration.jsonEncoder(),
                configuration.jsonDecoder(), properties);
        return new ReactiveNonCachingPokeApiClient(new WebClientEntityFactory(webClient,
                new PokeApiReactorEndpointConfiguration().endpointRegistry()));
    }
}
