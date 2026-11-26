package com.betwarrior.trainer.infrastructure.pokeapi.cache;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import reactor.core.publisher.Mono;
import com.betwarrior.trainer.infrastructure.config.PokeApiProperties;

/** Concurrent misses share a single load. Failures and missing entries are not remembered. */
public final class CatalogCache<V> {

    private final AsyncCache<String, V> entries;

    public CatalogCache(PokeApiProperties.Cache properties) {
        this(properties, Ticker.systemTicker());
    }

    CatalogCache(PokeApiProperties.Cache properties, Ticker ticker) {
        this.entries = Caffeine.newBuilder()
                .expireAfterWrite(properties.ttl())
                .maximumSize(properties.maxSize())
                .ticker(ticker)
                .buildAsync();
    }

    public Mono<V> get(String key, Supplier<Mono<V>> loader) {
        return Mono.defer(() -> {
            CompletableFuture<V> entry = entries.get(key, (k, executor) -> loader.get().toFuture());
            return Mono.fromFuture(entry, true).doOnTerminate(() -> forgetIfNotLoaded(key, entry));
        });
    }

    /** Caffeine also does this, but not necessarily before the subscriber is notified. */
    private void forgetIfNotLoaded(String key, CompletableFuture<V> entry) {
        if (entry.isCompletedExceptionally() || entry.join() == null) {
            entries.asMap().remove(key, entry);
        }
    }
}
