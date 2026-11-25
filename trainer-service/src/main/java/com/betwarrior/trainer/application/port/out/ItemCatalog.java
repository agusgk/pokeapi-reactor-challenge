package com.betwarrior.trainer.application.port.out;

import com.betwarrior.trainer.domain.pokemon.Item;
import reactor.core.publisher.Mono;

/** Empty when the item does not exist; {@link CatalogUnavailableException} when it could not be fetched. */
public interface ItemCatalog {

    Mono<Item> findItem(String name);
}
