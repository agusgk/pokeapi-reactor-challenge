package com.betwarrior.trainer.infrastructure.pokeapi.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import com.betwarrior.trainer.infrastructure.config.PokeApiProperties;

class CatalogCacheTest {

    private final AtomicLong nanos = new AtomicLong();
    private final AtomicInteger loads = new AtomicInteger();
    private final CatalogCache<Integer> cache = new CatalogCache<>(
            new PokeApiProperties.Cache(Duration.ofMinutes(10), 100), nanos::get);

    @Test
    void reloadsExpiredEntries() {
        load();
        nanos.addAndGet(Duration.ofMinutes(11).toNanos());

        assertThat(load()).isEqualTo(2);
    }

    @Test
    void keepsEntriesUntilTheyExpire() {
        load();
        nanos.addAndGet(Duration.ofMinutes(9).toNanos());

        assertThat(load()).isOne();
    }

    @Test
    void doesNotRememberMissingEntries() {
        cache.get("key", Mono::empty).block();

        assertThat(load()).isOne();
    }

    @Test
    void aCancelledSubscriberDoesNotCancelTheOthers() {
        Sinks.One<Integer> pending = Sinks.one();
        cache.get("key", pending::asMono).subscribe().dispose();

        pending.tryEmitValue(7);

        assertThat(cache.get("key", Mono::never).block(Duration.ofSeconds(1))).isEqualTo(7);
    }

    private Integer load() {
        return cache.get("key", () -> Mono.fromSupplier(loads::incrementAndGet)).block();
    }
}
