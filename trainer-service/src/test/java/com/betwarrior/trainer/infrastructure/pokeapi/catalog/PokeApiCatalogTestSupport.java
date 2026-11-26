package com.betwarrior.trainer.infrastructure.pokeapi.catalog;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import okhttp3.mockwebserver.MockResponse;
import org.junit.jupiter.api.AfterEach;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import skaro.pokeapi.PokeApiConfigurationProperties;
import skaro.pokeapi.PokeApiReactorBaseConfiguration;
import skaro.pokeapi.PokeApiReactorEndpointConfiguration;
import skaro.pokeapi.client.PokeApiClient;
import skaro.pokeapi.client.ReactiveNonCachingPokeApiClient;
import skaro.pokeapi.client.WebClientEntityFactory;
import com.betwarrior.trainer.infrastructure.config.PokeApiProperties;
import com.betwarrior.trainer.infrastructure.pokeapi.PokeApiStub;
import com.betwarrior.trainer.infrastructure.pokeapi.client.PokeApiGateway;

public abstract class PokeApiCatalogTestSupport {

    static final PokeApiProperties PROPERTIES = new PokeApiProperties(
            new PokeApiProperties.Cache(Duration.ofHours(1), 100),
            new PokeApiProperties.Resilience(Duration.ofMillis(500), 2, Duration.ofMillis(10)));

    final PokeApiStub pokeApi = new PokeApiStub();
    final PokeApiGateway gateway = new PokeApiGateway(client(), PROPERTIES.resilience());

    @AfterEach
    void stopServer() throws IOException {
        pokeApi.close();
    }

    static MockResponse json(String body) {
        return new MockResponse().addHeader("Content-Type", "application/json").setBody(body);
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
