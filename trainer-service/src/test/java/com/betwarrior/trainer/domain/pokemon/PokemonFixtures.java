package com.betwarrior.trainer.domain.pokemon;

import com.betwarrior.trainer.domain.species.SpeciesInfo;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PokemonFixtures {

    private PokemonFixtures() {
    }

    public static PokemonInstance captured(SpeciesInfo species, String ability, Gender gender, String... moves) {
        return captured(PokemonId.random(), species, ability, gender, moves);
    }

    public static PokemonInstance captured(PokemonId id, SpeciesInfo species, String ability, Gender gender,
            String... moves) {
        return PokemonInstance.capture(id, species, genetics(gender), new EffortValues(new Stats(252, 0, 0, 0, 4, 252)),
                ability, new MoveSet(List.of(moves)), "leftovers", metadata());
    }

    public static Genetics genetics(Gender gender) {
        return new Genetics(new IndividualValues(new Stats(31, 30, 29, 28, 27, 26)), Nature.JOLLY, gender, true);
    }

    public static CaptureMetadata metadata() {
        return new CaptureMetadata(new TrainerId(UUID.fromString("00000000-0000-0000-0000-000000000001")),
                "ultra-ball", Instant.parse("2024-01-01T10:00:00Z"), new Level(15), "route-1");
    }
}
