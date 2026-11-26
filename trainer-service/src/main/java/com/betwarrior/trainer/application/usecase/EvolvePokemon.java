package com.betwarrior.trainer.application.usecase;

import com.betwarrior.trainer.application.port.out.PokemonRepository;
import com.betwarrior.trainer.application.port.out.SpeciesCatalog;
import com.betwarrior.trainer.application.port.out.TrainerRepository;
import com.betwarrior.trainer.application.port.out.UnitOfWork;
import com.betwarrior.trainer.domain.exception.RuleViolationException;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.species.EvolutionChain;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import reactor.core.publisher.Mono;
import com.betwarrior.trainer.application.dto.StoredPokemon;

public class EvolvePokemon {

    private final TrainerRepository trainers;
    private final PokemonRepository pokemonRepository;
    private final SpeciesCatalog speciesCatalog;
    private final UnitOfWork unitOfWork;

    public EvolvePokemon(TrainerRepository trainers, PokemonRepository pokemonRepository,
            SpeciesCatalog speciesCatalog, UnitOfWork unitOfWork) {
        this.trainers = trainers;
        this.pokemonRepository = pokemonRepository;
        this.speciesCatalog = speciesCatalog;
        this.unitOfWork = unitOfWork;
    }

    public Mono<StoredPokemon> execute(Command command) {
        return findTrainerWithTeamMember(command)
                .then(pokemonRepository.findById(command.pokemonId()))
                .flatMap(pokemon -> Mono.zip(
                        speciesCatalog.requireSpecies(command.targetSpecies()),
                        findEvolutionChainOf(pokemon)))
                .flatMap(found -> unitOfWork.execute(() -> evolve(command, found.getT1(), found.getT2())));
    }

    private Mono<StoredPokemon> evolve(Command command, SpeciesInfo target, EvolutionChain chain) {
        return findTrainerWithTeamMember(command)
                .flatMap(trainer -> pokemonRepository.findById(command.pokemonId())
                        .map(pokemon -> command.evolve(pokemon, target, chain))
                        .flatMap(evolved -> pokemonRepository.update(evolved)
                                .then(trainers.save(trainer))
                                .thenReturn(new StoredPokemon(evolved, trainer.locationOf(evolved.id())))));
    }

    private Mono<Trainer> findTrainerWithTeamMember(Command command) {
        return trainers.findOrRegister(command.trainerId())
                .doOnNext(trainer -> trainer.requireInTeam(command.pokemonId()));
    }

    private Mono<EvolutionChain> findEvolutionChainOf(PokemonInstance pokemon) {
        String species = pokemon.species().name();
        return speciesCatalog.requireSpecies(species)
                .mapNotNull(SpeciesInfo::evolutionChainId)
                .flatMap(speciesCatalog::findEvolutionChain)
                .switchIfEmpty(Mono.error(() -> new RuleViolationException("INVALID_EVOLUTION",
                        "error.evolution.none", species)));
    }

    /** @param ability null to keep the ability slot of the current species */
    public record Command(TrainerId trainerId, PokemonId pokemonId, String targetSpecies, String ability) {

        private PokemonInstance evolve(PokemonInstance pokemon, SpeciesInfo target, EvolutionChain chain) {
            return ability == null
                    ? pokemon.evolveTo(target, chain)
                    : pokemon.evolveTo(target, chain, ability);
        }
    }
}
