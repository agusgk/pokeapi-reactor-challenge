package com.betwarrior.trainer.infrastructure.config;

import com.betwarrior.trainer.application.port.out.PokemonRepository;
import com.betwarrior.trainer.application.port.out.TrainerRepository;
import com.betwarrior.trainer.application.port.out.UnitOfWork;
import com.betwarrior.trainer.infrastructure.persistence.transaction.ConcurrencyProperties;
import com.betwarrior.trainer.infrastructure.persistence.repository.R2dbcPokemonRepository;
import com.betwarrior.trainer.infrastructure.persistence.repository.R2dbcTrainerRepository;
import com.betwarrior.trainer.infrastructure.persistence.transaction.R2dbcUnitOfWork;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.transaction.reactive.TransactionalOperator;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ConcurrencyProperties.class)
public class PersistenceConfiguration {

    @Bean
    public TrainerRepository trainerRepository(R2dbcEntityTemplate template) {
        return new R2dbcTrainerRepository(template);
    }

    @Bean
    public PokemonRepository pokemonRepository(R2dbcEntityTemplate template) {
        return new R2dbcPokemonRepository(template);
    }

    @Bean
    public UnitOfWork unitOfWork(TransactionalOperator transaction, ConcurrencyProperties concurrency) {
        return new R2dbcUnitOfWork(transaction, concurrency);
    }
}
