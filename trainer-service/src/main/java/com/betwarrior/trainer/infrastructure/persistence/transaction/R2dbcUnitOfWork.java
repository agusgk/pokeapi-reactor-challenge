package com.betwarrior.trainer.infrastructure.persistence.transaction;

import com.betwarrior.trainer.application.exception.ConcurrentUpdateException;
import com.betwarrior.trainer.application.port.out.UnitOfWork;
import java.util.function.Supplier;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

public class R2dbcUnitOfWork implements UnitOfWork {

    private final TransactionalOperator transaction;
    private final ConcurrencyProperties concurrency;

    public R2dbcUnitOfWork(TransactionalOperator transaction, ConcurrencyProperties concurrency) {
        this.transaction = transaction;
        this.concurrency = concurrency;
    }

    @Override
    public <T> Mono<T> execute(Supplier<Mono<T>> work) {
        return transaction.transactional(Mono.defer(work))
                .retryWhen(Retry.backoff(concurrency.maxRetries(), concurrency.backoff())
                        .maxBackoff(concurrency.maxBackoff())
                        .filter(this::isCollision)
                        .onRetryExhaustedThrow((retry, signal) -> new ConcurrentUpdateException(signal.failure())));
    }

    private boolean isCollision(Throwable failure) {
        return failure instanceof OptimisticLockingFailureException || failure instanceof DuplicateKeyException;
    }
}
