package com.betwarrior.trainer.application.usecase;

import com.betwarrior.trainer.application.exception.CatalogUnavailableException;
import com.betwarrior.trainer.application.port.out.PokemonRepository;
import com.betwarrior.trainer.application.port.out.SpeciesCatalog;
import com.betwarrior.trainer.application.port.out.TrainerRepository;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.pokemon.SpeciesRef;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import com.betwarrior.trainer.application.dto.ActiveTeam;

public class GetActiveTeam {

    private final TrainerRepository trainers;
    private final PokemonRepository pokemonRepository;
    private final SpeciesCatalog speciesCatalog;

    public GetActiveTeam(TrainerRepository trainers, PokemonRepository pokemonRepository,
            SpeciesCatalog speciesCatalog) {
        this.trainers = trainers;
        this.pokemonRepository = pokemonRepository;
        this.speciesCatalog = speciesCatalog;
    }

    public Mono<ActiveTeam> execute(TrainerId trainerId) {
        return trainers.findOrRegister(trainerId).flatMap(trainer -> composeTeam(trainer.team()));
    }

    private Mono<ActiveTeam> composeTeam(SortedMap<Integer, PokemonId> slots) {
        return pokemonRepository.findAllById(slots.values())
                .collectMap(PokemonInstance::id)
                .zipWhen(specimens -> findSpeciesOf(specimens.values()))
                .map(found -> composeTeam(slots, found.getT1(), found.getT2()));
    }

    private ActiveTeam composeTeam(SortedMap<Integer, PokemonId> slots, Map<PokemonId, PokemonInstance> specimens,
            Map<String, SpeciesInfo> species) {
        List<ActiveTeam.Member> members = slots.entrySet().stream()
                .map(entry -> {
                    PokemonInstance pokemon = specimens.get(entry.getValue());
                    Optional<SpeciesInfo> info = Optional.ofNullable(species.get(pokemon.species().name()));
                    return new ActiveTeam.Member(entry.getKey(), pokemon, info);
                })
                .toList();
        return new ActiveTeam(members);
    }

    private Mono<Map<String, SpeciesInfo>> findSpeciesOf(Iterable<PokemonInstance> specimens) {
        return Flux.fromIterable(specimens)
                .map(PokemonInstance::species)
                .distinct()
                .flatMap(this::findSpeciesIfAvailable)
                .collectMap(SpeciesInfo::name);
    }

    private Mono<SpeciesInfo> findSpeciesIfAvailable(SpeciesRef species) {
        return speciesCatalog.findSpecies(species.name())
                .onErrorResume(CatalogUnavailableException.class, unavailable -> Mono.empty());
    }
}
