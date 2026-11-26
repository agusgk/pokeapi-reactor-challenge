package com.betwarrior.trainer.infrastructure.pokeapi.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.betwarrior.trainer.application.exception.CatalogUnavailableException;
import com.betwarrior.trainer.domain.pokemon.Gender;
import com.betwarrior.trainer.domain.pokemon.Stats;
import com.betwarrior.trainer.domain.species.AbilitySlot;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.SocketPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

class PokeApiSpeciesCatalogTest extends PokeApiCatalogTestSupport {

    private final PokeApiSpeciesCatalog catalog = new PokeApiSpeciesCatalog(gateway, PROPERTIES.cache());

    @Test
    void mapsTheSpeciesAndItsDefaultVariety() {
        StepVerifier.create(catalog.findSpecies("pikachu"))
                .assertNext(pikachu -> {
                    assertThat(pikachu.id()).isEqualTo(25);
                    assertThat(pikachu.name()).isEqualTo("pikachu");
                    assertThat(pikachu.types()).containsExactly("electric");
                    assertThat(pikachu.baseStats()).isEqualTo(new Stats(35, 55, 40, 50, 50, 90));
                    assertThat(pikachu.abilities()).containsExactly(new AbilitySlot(1, "static", false),
                            new AbilitySlot(3, "lightning-rod", true));
                    assertThat(pikachu.canLearn("thunderbolt")).isTrue();
                    assertThat(pikachu.genderRate().allows(Gender.GENDERLESS)).isFalse();
                    assertThat(pikachu.sprites().normal()).endsWith("/pokemon/25.png");
                    assertThat(pikachu.sprites().shiny()).endsWith("/shiny/25.png");
                    assertThat(pikachu.evolutionChainId()).isEqualTo(10);
                })
                .verifyComplete();
    }

    @Test
    void usesTheDefaultVarietyWhenItsNameDiffersFromTheSpecies() {
        StepVerifier.create(catalog.findSpecies("wormadam"))
                .assertNext(wormadam -> {
                    assertThat(wormadam.name()).isEqualTo("wormadam");
                    assertThat(wormadam.abilityNamed("overcoat").hidden()).isTrue();
                })
                .verifyComplete();

        assertThat(pokeApi.requestsTo("/pokemon/wormadam-plant")).isOne();
    }

    @Test
    void mapsBranchedEvolutionChains() {
        StepVerifier.create(catalog.findEvolutionChain(67))
                .assertNext(chain -> {
                    assertThat(chain.allowsDirectEvolution("eevee", "vaporeon")).isTrue();
                    assertThat(chain.allowsDirectEvolution("eevee", "sylveon")).isTrue();
                    assertThat(chain.allowsDirectEvolution("vaporeon", "jolteon")).isFalse();
                })
                .verifyComplete();
    }

    @Test
    void mapsLinearEvolutionChains() {
        StepVerifier.create(catalog.findEvolutionChain(1))
                .assertNext(chain -> {
                    assertThat(chain.allowsDirectEvolution("bulbasaur", "ivysaur")).isTrue();
                    assertThat(chain.allowsDirectEvolution("ivysaur", "venusaur")).isTrue();
                    assertThat(chain.allowsDirectEvolution("bulbasaur", "venusaur")).isFalse();
                })
                .verifyComplete();
    }

    @Test
    void someSpeciesHaveNoEvolutionChainYet() {
        pokeApi.respondOnce("/pokemon-species/pikachu", json("""
                {"id": 25, "name": "pikachu", "gender_rate": 4, "evolution_chain": null, "varieties": [
                  {"is_default": true, "pokemon": {"name": "pikachu"}}]}"""));

        StepVerifier.create(catalog.findSpecies("pikachu"))
                .assertNext(pikachu -> assertThat(pikachu.evolutionChainId()).isNull())
                .verifyComplete();
    }

    @Test
    void isEmptyForAnUnknownSpecies() {
        StepVerifier.create(catalog.findSpecies("agumon")).verifyComplete();
    }

    @Test
    void doesNotRetryAnUnknownSpecies() {
        catalog.findSpecies("agumon").block();

        assertThat(pokeApi.requestsTo("/pokemon-species/agumon")).isOne();
    }

    @Test
    void cachesSpecies() {
        catalog.findSpecies("pikachu").block();
        catalog.findSpecies("Pikachu").block();

        assertThat(pokeApi.requestsTo("/pokemon/pikachu")).isOne();
    }

    @Test
    void concurrentRequestsForTheSameSpeciesShareOneCall() {
        Flux.range(0, 10).flatMap(i -> catalog.findSpecies("pikachu")).blockLast();

        assertThat(pokeApi.requestsTo("/pokemon/pikachu")).isOne();
    }

    @ParameterizedTest
    @ValueSource(ints = {429, 500, 503})
    void retriesTransientFailures(int status) {
        pokeApi.respondOnce("/pokemon/pikachu", new MockResponse().setResponseCode(status));
        pokeApi.respondOnce("/pokemon/pikachu", new MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST));

        StepVerifier.create(catalog.findSpecies("pikachu").map(SpeciesInfo::name))
                .expectNext("pikachu")
                .verifyComplete();
    }

    @Test
    void retriesSlowResponses() {
        pokeApi.respondOnce("/pokemon/pikachu", new MockResponse().setHeadersDelay(2, TimeUnit.SECONDS));

        StepVerifier.create(catalog.findSpecies("pikachu").map(SpeciesInfo::name))
                .expectNext("pikachu")
                .verifyComplete();
    }

    @Test
    void givesUpAfterTheConfiguredRetries() {
        pokeApi.failEverythingWith(new MockResponse().setResponseCode(500));

        StepVerifier.create(catalog.findSpecies("pikachu")).verifyError(CatalogUnavailableException.class);

        assertThat(pokeApi.requestsTo("/pokemon-species/pikachu")).isEqualTo(3);
    }

    @Test
    void doesNotRetryClientErrors() {
        pokeApi.failEverythingWith(new MockResponse().setResponseCode(403));

        StepVerifier.create(catalog.findSpecies("pikachu")).verifyError(CatalogUnavailableException.class);

        assertThat(pokeApi.requestsTo("/pokemon-species/pikachu")).isOne();
    }

    @Test
    void reportsUnreadableResponsesAsUnavailable() {
        pokeApi.failEverythingWith(new MockResponse().setBody("<html/>").addHeader("Content-Type", "application/json"));

        StepVerifier.create(catalog.findSpecies("pikachu")).verifyError(CatalogUnavailableException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{}",
        "{'id': 25, 'name': 'pikachu', 'gender_rate': 4, 'varieties': null}",
        "{'id': 25, 'name': 'pikachu', 'gender_rate': 4, 'varieties': [{'is_default': null}]}",
        "{'id': 25, 'name': 'pikachu', 'gender_rate': 4, 'varieties': [{'is_default': true, 'pokemon': null}]}",
        "{'id': 25, 'name': null, 'gender_rate': 4, 'varieties': [{'is_default': true, 'pokemon': {'name': 'pikachu'}}]}",
        "{'id': 25, 'name': ' ', 'gender_rate': 4, 'varieties': [{'is_default': true, 'pokemon': {'name': 'pikachu'}}]}"})
    void reportsIncompleteSpeciesAsUnavailable(String species) {
        pokeApi.respondOnce("/pokemon-species/pikachu", json(species.replace('\'', '"')));

        StepVerifier.create(catalog.findSpecies("pikachu")).verifyError(CatalogUnavailableException.class);
    }

    @ParameterizedTest
    @MethodSource("namesThatCannotBeStored")
    void reportsNamesThatCannotBeStoredAsUnavailable(String name) {
        pokeApi.respondOnce("/pokemon-species/pikachu", json("""
                {"id": 25, "name": "%s", "gender_rate": 4, "varieties": [
                  {"is_default": true, "pokemon": {"name": "pikachu"}}]}""".formatted(name)));

        StepVerifier.create(catalog.findSpecies("pikachu")).verifyError(CatalogUnavailableException.class);
    }

    static Stream<String> namesThatCannotBeStored() {
        return Stream.of("n".repeat(101), "a\\u0000b");
    }

    @Test
    void doesNotCacheFailures() {
        pokeApi.failEverythingWith(new MockResponse().setResponseCode(500));
        StepVerifier.create(catalog.findSpecies("pikachu")).verifyError(CatalogUnavailableException.class);
        pokeApi.reset();

        StepVerifier.create(catalog.findSpecies("pikachu")).expectNextCount(1).verifyComplete();
    }
}
