package com.betwarrior.trainer.application.port.out;

import com.betwarrior.trainer.domain.species.EvolutionChain;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import reactor.core.publisher.Mono;

/** Empty when the resource does not exist; {@link CatalogUnavailableException} when it could not be fetched. */
public interface SpeciesCatalog {

    Mono<SpeciesInfo> findSpecies(String nameOrId);

    Mono<EvolutionChain> findEvolutionChain(int id);
}
