package com.betwarrior.trainer.infrastructure.pokeapi.catalog;

import com.betwarrior.trainer.application.port.out.ItemCatalog;
import com.betwarrior.trainer.domain.pokemon.Item;
import java.util.Locale;
import reactor.core.publisher.Mono;
import com.betwarrior.trainer.infrastructure.config.PokeApiProperties;
import com.betwarrior.trainer.infrastructure.pokeapi.cache.CatalogCache;
import com.betwarrior.trainer.infrastructure.pokeapi.client.PokeApiGateway;
import com.betwarrior.trainer.infrastructure.pokeapi.mapper.PokeApiMapper;

public class PokeApiItemCatalog implements ItemCatalog {

    private final PokeApiGateway pokeApi;
    private final CatalogCache<Item> items;

    public PokeApiItemCatalog(PokeApiGateway pokeApi, PokeApiProperties.Cache cache) {
        this.pokeApi = pokeApi;
        this.items = new CatalogCache<>(cache);
    }

    @Override
    public Mono<Item> findItem(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        return items.get(key, () -> pokeApi.fetch(skaro.pokeapi.resource.item.Item.class, key, PokeApiMapper::toItem));
    }
}
