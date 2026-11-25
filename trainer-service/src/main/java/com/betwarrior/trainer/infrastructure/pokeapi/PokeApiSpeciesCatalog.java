package com.betwarrior.trainer.infrastructure.pokeapi;

import com.betwarrior.trainer.application.port.out.SpeciesCatalog;
import com.betwarrior.trainer.domain.species.EvolutionChain;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import java.util.Locale;
import java.util.function.Function;
import reactor.core.publisher.Mono;
import skaro.pokeapi.resource.pokemon.Pokemon;
import skaro.pokeapi.resource.pokemonspecies.PokemonSpecies;

public class PokeApiSpeciesCatalog implements SpeciesCatalog {

    private final PokeApiGateway pokeApi;
    private final CatalogCache<SpeciesInfo> species;
    private final CatalogCache<EvolutionChain> evolutionChains;

    public PokeApiSpeciesCatalog(PokeApiGateway pokeApi, PokeApiProperties.Cache cache) {
        this.pokeApi = pokeApi;
        this.species = new CatalogCache<>(cache);
        this.evolutionChains = new CatalogCache<>(cache);
    }

    @Override
    public Mono<SpeciesInfo> findSpecies(String nameOrId) {
        String key = nameOrId.toLowerCase(Locale.ROOT);
        return species.get(key, () -> fetchSpecies(key));
    }

    @Override
    public Mono<EvolutionChain> findEvolutionChain(int id) {
        String key = String.valueOf(id);
        return evolutionChains.get(key, () -> pokeApi.fetch(skaro.pokeapi.resource.evolutionchain.EvolutionChain.class,
                key, PokeApiMapper::toEvolutionChain));
    }

    private Mono<SpeciesInfo> fetchSpecies(String nameOrId) {
        return pokeApi.fetch(PokemonSpecies.class, nameOrId, Function.identity())
                .flatMap(found -> pokeApi.fetch(Pokemon.class, PokeApiMapper.defaultVarietyOf(found),
                        pokemon -> PokeApiMapper.toSpeciesInfo(found, pokemon)));
    }
}
