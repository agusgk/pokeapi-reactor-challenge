package com.betwarrior.trainer.application.port.out;

import java.util.function.Supplier;
import reactor.core.publisher.Mono;

/**
 * Runs the work atomically. The work may run more than once when it collides with a concurrent update,
 * so it must read again everything it modifies. {@link ConcurrentUpdateException} when collisions persist.
 */
public interface UnitOfWork {

    <T> Mono<T> execute(Supplier<Mono<T>> work);
}
