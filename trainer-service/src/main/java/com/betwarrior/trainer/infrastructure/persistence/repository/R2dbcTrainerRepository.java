package com.betwarrior.trainer.infrastructure.persistence.repository;

import com.betwarrior.trainer.application.port.out.TrainerRepository;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.trainer.Location;
import com.betwarrior.trainer.domain.trainer.Trainer;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.IntFunction;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.data.relational.core.query.Criteria;
import org.springframework.data.relational.core.query.Query;
import reactor.core.publisher.Mono;
import com.betwarrior.trainer.infrastructure.persistence.entity.StorageRow;
import com.betwarrior.trainer.infrastructure.persistence.entity.TrainerRow;

public class R2dbcTrainerRepository implements TrainerRepository {

    private static final String DELETE_MISSING_STORAGE =
            "DELETE FROM storage WHERE trainer_id = :trainer AND pokemon_id <> ALL(:pokemon)";

    private static final String UPSERT_STORAGE = """
            INSERT INTO storage (trainer_id, pokemon_id, location, slot)
            SELECT :trainer, placed.* FROM unnest(:pokemon, :locations, :slots) AS placed
            ON CONFLICT (pokemon_id) DO UPDATE
            SET location = excluded.location, slot = excluded.slot, placed_at = clock_timestamp()
            WHERE (storage.location, storage.slot) IS DISTINCT FROM (excluded.location, excluded.slot)""";

    private final R2dbcEntityTemplate template;

    public R2dbcTrainerRepository(R2dbcEntityTemplate template) {
        this.template = template;
    }

    @Override
    public Mono<Trainer> findById(TrainerId id) {
        return template.selectOne(Query.query(Criteria.where("id").is(id.value())), TrainerRow.class)
                .flatMap(row -> findStorage(id).map(storage -> Trainer.restore(id, row.version(), storage)));
    }

    @Override
    public Mono<Void> save(Trainer trainer) {
        return saveVersion(new TrainerRow(trainer.id().value(), trainer.version()))
                .then(saveStorage(trainer));
    }

    private Mono<Map<PokemonId, Location>> findStorage(TrainerId id) {
        return template.select(Query.query(Criteria.where("trainer_id").is(id.value())), StorageRow.class)
                .collectMap(StorageRow::pokemon, StorageRow::toLocation);
    }

    private Mono<TrainerRow> saveVersion(TrainerRow row) {
        return row.version() == null ? template.insert(row) : template.update(row);
    }

    private Mono<Void> saveStorage(Trainer trainer) {
        List<StorageRow> rows = trainer.storage().entrySet().stream()
                .map(entry -> toRow(trainer.id(), entry.getKey(), entry.getValue()))
                .toList();
        UUID[] pokemon = column(rows, StorageRow::pokemonId, UUID[]::new);
        return deleteMissing(trainer.id(), pokemon).then(upsert(trainer.id(), pokemon, rows));
    }

    private Mono<Void> deleteMissing(TrainerId trainer, UUID[] pokemon) {
        return template.getDatabaseClient().sql(DELETE_MISSING_STORAGE)
                .bind("trainer", trainer.value())
                .bind("pokemon", pokemon)
                .then();
    }

    private Mono<Void> upsert(TrainerId trainer, UUID[] pokemon, List<StorageRow> rows) {
        return template.getDatabaseClient().sql(UPSERT_STORAGE)
                .bind("trainer", trainer.value())
                .bind("pokemon", pokemon)
                .bind("locations", column(rows, StorageRow::location, String[]::new))
                .bind("slots", column(rows, StorageRow::slot, Integer[]::new))
                .then();
    }

    private static <T> T[] column(List<StorageRow> rows, Function<StorageRow, T> getter,
            IntFunction<T[]> array) {
        return rows.stream().map(getter).toArray(array);
    }

    private static StorageRow toRow(TrainerId trainer, PokemonId pokemon, Location location) {
        return switch (location) {
            case Location.Team(int slot) -> new StorageRow(pokemon.value(), trainer.value(), StorageRow.TEAM, slot);
            case Location.Box() -> new StorageRow(pokemon.value(), trainer.value(), StorageRow.BOX, null);
        };
    }
}
