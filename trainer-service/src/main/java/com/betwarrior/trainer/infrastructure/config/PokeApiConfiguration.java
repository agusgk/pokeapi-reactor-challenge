package com.betwarrior.trainer.infrastructure.config;

import com.betwarrior.trainer.application.port.out.ItemCatalog;
import com.betwarrior.trainer.application.port.out.SpeciesCatalog;
import com.betwarrior.trainer.infrastructure.pokeapi.PokeApiGateway;
import com.betwarrior.trainer.infrastructure.pokeapi.PokeApiItemCatalog;
import com.betwarrior.trainer.infrastructure.pokeapi.PokeApiProperties;
import com.betwarrior.trainer.infrastructure.pokeapi.PokeApiSpeciesCatalog;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import reactor.netty.http.client.HttpClient;
import skaro.pokeapi.PokeApiReactorNonCachingConfiguration;
import skaro.pokeapi.client.PokeApiClient;

/** Uses the client without cache: this service caches its own, much smaller, model. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PokeApiProperties.class)
@Import(PokeApiReactorNonCachingConfiguration.class)
public class PokeApiConfiguration {

    @Bean
    public HttpClient pokeApiHttpClient() {
        return HttpClient.create().compress(true);
    }

    @Bean
    public PokeApiGateway pokeApiGateway(PokeApiClient client, PokeApiProperties properties) {
        return new PokeApiGateway(client, properties.resilience());
    }

    @Bean
    public SpeciesCatalog speciesCatalog(PokeApiGateway pokeApi, PokeApiProperties properties) {
        return new PokeApiSpeciesCatalog(pokeApi, properties.cache());
    }

    @Bean
    public ItemCatalog itemCatalog(PokeApiGateway pokeApi, PokeApiProperties properties) {
        return new PokeApiItemCatalog(pokeApi, properties.cache());
    }
}
