package com.betwarrior.trainer.infrastructure.pokeapi;

import static org.assertj.core.api.Assertions.assertThat;

import com.betwarrior.trainer.domain.pokemon.Item;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import reactor.test.StepVerifier;

class PokeApiItemCatalogTest extends PokeApiCatalogTestSupport {

    private final PokeApiItemCatalog catalog = new PokeApiItemCatalog(gateway, PROPERTIES.cache());

    @ParameterizedTest
    @CsvSource({"poke-ball,true", "net-ball,true", "level-ball,true", "leftovers,false", "potion,false"})
    void knowsWhichItemsArePokeballs(String name, boolean pokeball) {
        StepVerifier.create(catalog.findItem(name)).expectNext(new Item(name, pokeball)).verifyComplete();
    }

    @Test
    void isEmptyForAnUnknownItem() {
        StepVerifier.create(catalog.findItem("digivice")).verifyComplete();
    }

    @Test
    void cachesItems() {
        catalog.findItem("potion").block();
        catalog.findItem("potion").block();

        assertThat(pokeApi.requestsTo("/item/potion")).isOne();
    }
}
