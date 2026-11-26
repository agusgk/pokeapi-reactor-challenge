package com.betwarrior.trainer.application.port;

import com.betwarrior.trainer.application.exception.CatalogUnavailableException;
import com.betwarrior.trainer.application.port.out.ItemCatalog;
import com.betwarrior.trainer.application.port.out.SpeciesCatalog;
import com.betwarrior.trainer.domain.pokemon.Item;
import com.betwarrior.trainer.domain.species.EvolutionChain;
import com.betwarrior.trainer.domain.species.SpeciesFixtures;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import reactor.core.publisher.Mono;

public class FakeCatalog implements SpeciesCatalog, ItemCatalog {

    private static final Map<String, SpeciesInfo> SPECIES = Stream.of(SpeciesFixtures.pikachu(),
                    SpeciesFixtures.eevee(), SpeciesFixtures.vaporeon(), SpeciesFixtures.magikarp(),
                    SpeciesFixtures.gyarados())
            .collect(Collectors.toMap(SpeciesInfo::name, Function.identity()));
    private static final Map<String, Item> ITEMS = Stream.of(new Item("poke-ball", true),
                    new Item("leftovers", false))
            .collect(Collectors.toMap(Item::name, Function.identity()));
    private static final Map<Integer, EvolutionChain> CHAINS = Map.of(
            64, SpeciesFixtures.magikarpChain(),
            67, SpeciesFixtures.eeveeChain());

    private final Set<String> unavailable = new HashSet<>();
    private final List<String> requestedSpecies = new ArrayList<>();
    private boolean transactionInProgress;

    public void makeUnavailable(String name) {
        unavailable.add(name);
    }

    /** Asking a remote service while a transaction is open would hold a database connection for too long. */
    public void transactionInProgress(boolean inProgress) {
        transactionInProgress = inProgress;
    }

    public List<String> requestedSpecies() {
        return requestedSpecies;
    }

    @Override
    public Mono<SpeciesInfo> findSpecies(String nameOrId) {
        return Mono.defer(() -> {
            requestedSpecies.add(nameOrId);
            return find(SPECIES, nameOrId);
        });
    }

    @Override
    public Mono<EvolutionChain> findEvolutionChain(int id) {
        return Mono.defer(() -> find(CHAINS, id));
    }

    @Override
    public Mono<Item> findItem(String name) {
        return Mono.defer(() -> find(ITEMS, name));
    }

    private <K, T> Mono<T> find(Map<K, T> source, K key) {
        if (transactionInProgress) {
            return Mono.error(new AssertionError("The catalog was asked for %s inside a transaction".formatted(key)));
        }
        return unavailable.contains(key)
                ? Mono.error(new CatalogUnavailableException(new IllegalStateException(key.toString())))
                : Mono.justOrEmpty(source.get(key));
    }
}
