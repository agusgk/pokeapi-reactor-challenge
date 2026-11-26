package com.betwarrior.trainer.infrastructure.persistence.repository;

import com.betwarrior.trainer.application.port.out.PokemonRepository;
import com.betwarrior.trainer.domain.pokemon.PokemonId;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.trainer.TrainerId;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.data.relational.core.query.Criteria;
import org.springframework.data.relational.core.query.Query;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import com.betwarrior.trainer.infrastructure.persistence.entity.PokemonRow;
import com.betwarrior.trainer.infrastructure.persistence.entity.StorageRow;

public class R2dbcPokemonRepository implements PokemonRepository {

    private final R2dbcEntityTemplate template;

    public R2dbcPokemonRepository(R2dbcEntityTemplate template) {
        this.template = template;
    }

    @Override
    public Mono<Void> add(PokemonInstance pokemon) {
        return template.insert(PokemonRow.from(pokemon)).then();
    }

    @Override
    public Mono<Void> update(PokemonInstance pokemon) {
        return template.update(PokemonRow.from(pokemon)).then();
    }

    @Override
    public Mono<PokemonInstance> findById(PokemonId id) {
        return template.selectOne(Query.query(Criteria.where("id").is(id.value())), PokemonRow.class)
                .map(PokemonRow::toDomain);
    }

    @Override
    public Flux<PokemonInstance> findAllById(Collection<PokemonId> ids) {
        List<UUID> values = ids.stream().map(PokemonId::value).toList();
        return values.isEmpty()
                ? Flux.empty()
                : template.select(Query.query(Criteria.where("id").in(values)), PokemonRow.class)
                        .map(PokemonRow::toDomain);
    }

    @Override
    public Flux<PokemonInstance> findBoxed(TrainerId trainerId, long offset, int limit) {
        return template.getDatabaseClient().sql("""
                        SELECT pokemon.*
                        FROM storage JOIN pokemon ON pokemon.id = storage.pokemon_id
                        WHERE storage.trainer_id = :trainer AND storage.location = 'BOX'
                        ORDER BY storage.placed_at, pokemon.id
                        LIMIT :limit OFFSET :offset""")
                .bind("trainer", trainerId.value())
                .bind("limit", limit)
                .bind("offset", offset)
                .map((row, metadata) -> template.getConverter().read(PokemonRow.class, row, metadata))
                .all()
                .map(PokemonRow::toDomain);
    }

    @Override
    public Mono<Long> countBoxed(TrainerId trainerId) {
        return template.count(Query.query(Criteria.where("trainer_id").is(trainerId.value())
                .and("location").is(StorageRow.BOX)), StorageRow.class);
    }
}
