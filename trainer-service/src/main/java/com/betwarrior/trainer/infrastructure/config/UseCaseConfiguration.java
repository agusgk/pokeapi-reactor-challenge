package com.betwarrior.trainer.infrastructure.config;

import com.betwarrior.trainer.application.port.out.ItemCatalog;
import com.betwarrior.trainer.application.port.out.PokemonRepository;
import com.betwarrior.trainer.application.port.out.SpeciesCatalog;
import com.betwarrior.trainer.application.port.out.TrainerRepository;
import com.betwarrior.trainer.application.port.out.UnitOfWork;
import com.betwarrior.trainer.application.usecase.CapturePokemon;
import com.betwarrior.trainer.application.usecase.EvolvePokemon;
import com.betwarrior.trainer.application.usecase.GetActiveTeam;
import com.betwarrior.trainer.application.usecase.GetBox;
import com.betwarrior.trainer.application.usecase.GetPokemonDetail;
import com.betwarrior.trainer.application.usecase.MovePokemon;
import com.betwarrior.trainer.domain.trainer.StoragePolicy;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(StorageProperties.class)
public class UseCaseConfiguration {

    @Bean
    public StoragePolicy storagePolicy(StorageProperties properties) {
        return properties.toPolicy();
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public CapturePokemon capturePokemon(SpeciesCatalog speciesCatalog, ItemCatalog itemCatalog,
            TrainerRepository trainers, PokemonRepository pokemonRepository, UnitOfWork unitOfWork,
            StoragePolicy storagePolicy, Clock clock) {
        return new CapturePokemon(speciesCatalog, itemCatalog, trainers, pokemonRepository, unitOfWork,
                storagePolicy, clock);
    }

    @Bean
    public GetPokemonDetail getPokemonDetail(TrainerRepository trainers, PokemonRepository pokemonRepository) {
        return new GetPokemonDetail(trainers, pokemonRepository);
    }

    @Bean
    public GetActiveTeam getActiveTeam(TrainerRepository trainers, PokemonRepository pokemonRepository,
            SpeciesCatalog speciesCatalog) {
        return new GetActiveTeam(trainers, pokemonRepository, speciesCatalog);
    }

    @Bean
    public GetBox getBox(PokemonRepository pokemonRepository) {
        return new GetBox(pokemonRepository);
    }

    @Bean
    public MovePokemon movePokemon(TrainerRepository trainers, PokemonRepository pokemonRepository,
            UnitOfWork unitOfWork, StoragePolicy storagePolicy) {
        return new MovePokemon(trainers, pokemonRepository, unitOfWork, storagePolicy);
    }

    @Bean
    public EvolvePokemon evolvePokemon(TrainerRepository trainers, PokemonRepository pokemonRepository,
            SpeciesCatalog speciesCatalog, UnitOfWork unitOfWork) {
        return new EvolvePokemon(trainers, pokemonRepository, speciesCatalog, unitOfWork);
    }
}
