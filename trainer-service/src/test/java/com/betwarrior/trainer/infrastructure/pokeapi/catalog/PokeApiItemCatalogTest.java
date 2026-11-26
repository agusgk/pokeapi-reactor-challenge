package com.betwarrior.trainer.infrastructure.pokeapi.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.betwarrior.trainer.application.exception.CatalogUnavailableException;
import com.betwarrior.trainer.domain.pokemon.Item;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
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

    @ParameterizedTest
    @MethodSource("namesThatCannotBeStored")
    void reportsNamesThatCannotBeStoredAsUnavailable(String name) {
        pokeApi.respondOnce("/item/potion", json("""
                {"id": 17, "name": "%s", "category": {"name": "healing"}}""".formatted(name)));

        StepVerifier.create(catalog.findItem("potion")).verifyError(CatalogUnavailableException.class);
    }

    static Stream<String> namesThatCannotBeStored() {
        return Stream.of(" ", "n".repeat(101), "a\\u0000b");
    }

    @Test
    void cachesItems() {
        catalog.findItem("potion").block();
        catalog.findItem("potion").block();

        assertThat(pokeApi.requestsTo("/item/potion")).isOne();
    }
}
