package com.betwarrior.trainer.infrastructure.pokeapi.mapper;

import com.betwarrior.trainer.domain.exception.InvariantViolationException;
import com.betwarrior.trainer.domain.pokemon.Item;
import com.betwarrior.trainer.domain.pokemon.Stat;
import com.betwarrior.trainer.domain.pokemon.Stats;
import com.betwarrior.trainer.domain.species.AbilitySlot;
import com.betwarrior.trainer.domain.species.EvolutionChain;
import com.betwarrior.trainer.domain.species.EvolutionStage;
import com.betwarrior.trainer.domain.species.GenderRate;
import com.betwarrior.trainer.domain.species.SpeciesInfo;
import com.betwarrior.trainer.domain.species.Sprites;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import skaro.pokeapi.resource.ApiResource;
import skaro.pokeapi.resource.evolutionchain.ChainLink;
import skaro.pokeapi.resource.pokemon.Pokemon;
import skaro.pokeapi.resource.pokemon.PokemonAbility;
import skaro.pokeapi.resource.pokemon.PokemonType;
import skaro.pokeapi.resource.pokemonspecies.PokemonSpecies;
import skaro.pokeapi.resource.pokemonspecies.PokemonSpeciesVariety;

public final class PokeApiMapper {

    private static final Set<String> POKEBALL_CATEGORIES = Set.of("standard-balls", "special-balls", "apricorn-balls");

    private static final int MAX_NAME_LENGTH = 100;

    private PokeApiMapper() {
    }

    public record SpeciesWithVariety(PokemonSpecies species, String variety) {
    }

    public static SpeciesWithVariety withDefaultVariety(PokemonSpecies species) {
        String variety = species.getVarieties().stream()
                .filter(PokemonSpeciesVariety::getIsDefault)
                .findFirst()
                .map(found -> found.getPokemon().getName())
                .orElseGet(species::getName);
        return new SpeciesWithVariety(species, requireName(variety));
    }

    public static SpeciesInfo toSpeciesInfo(PokemonSpecies species, Pokemon pokemon) {
        return new SpeciesInfo(
                species.getId(),
                requireName(species.getName()),
                toTypes(pokemon),
                toBaseStats(pokemon),
                toAbilities(pokemon),
                toLearnableMoves(pokemon),
                new GenderRate(species.getGenderRate()),
                new Sprites(pokemon.getSprites().getFrontDefault(), pokemon.getSprites().getFrontShiny()),
                toId(species.getEvolutionChain()));
    }

    public static EvolutionChain toEvolutionChain(skaro.pokeapi.resource.evolutionchain.EvolutionChain chain) {
        return new EvolutionChain(toStage(chain.getChain()));
    }

    public static Item toItem(skaro.pokeapi.resource.item.Item item) {
        return new Item(requireName(item.getName()), POKEBALL_CATEGORIES.contains(item.getCategory().getName()));
    }

    private static List<String> toTypes(Pokemon pokemon) {
        return pokemon.getTypes().stream()
                .sorted(Comparator.comparing(PokemonType::getSlot))
                .map(type -> type.getType().getName())
                .toList();
    }

    private static Stats toBaseStats(Pokemon pokemon) {
        Map<String, Integer> valuesByName = pokemon.getStats().stream()
                .collect(Collectors.toMap(stat -> stat.getStat().getName(), stat -> stat.getBaseStat()));
        return Stats.from(stat -> valuesByName.get(nameOf(stat)));
    }

    private static String nameOf(Stat stat) {
        return switch (stat) {
            case HP -> "hp";
            case ATTACK -> "attack";
            case DEFENSE -> "defense";
            case SPECIAL_ATTACK -> "special-attack";
            case SPECIAL_DEFENSE -> "special-defense";
            case SPEED -> "speed";
        };
    }

    private static List<AbilitySlot> toAbilities(Pokemon pokemon) {
        return pokemon.getAbilities().stream()
                .sorted(Comparator.comparing(PokemonAbility::getSlot))
                .map(ability -> new AbilitySlot(ability.getSlot(), requireName(ability.getAbility().getName()),
                        ability.getIsHidden()))
                .toList();
    }

    private static Set<String> toLearnableMoves(Pokemon pokemon) {
        return pokemon.getMoves().stream().map(move -> move.getMove().getName()).collect(Collectors.toSet());
    }

    private static EvolutionStage toStage(ChainLink link) {
        return new EvolutionStage(link.getSpecies().getName(),
                link.getEvolvesTo().stream().map(PokeApiMapper::toStage).toList());
    }

    /** These names end up in the database, so a corrupt response has to be rejected before it gets there. */
    private static String requireName(String name) {
        if (name == null || name.isBlank() || name.length() > MAX_NAME_LENGTH
                || name.chars().anyMatch(Character::isISOControl)) {
            throw new InvariantViolationException("error.invariant.invalid-name", name);
        }
        return name;
    }

    /** PokeAPI references without a name only carry a url ending in the id, such as ".../evolution-chain/67/". */
    private static Integer toId(ApiResource<?> reference) {
        if (reference == null) {
            return null;
        }
        String[] segments = reference.getUrl().split("/");
        return Integer.valueOf(segments[segments.length - 1]);
    }
}
