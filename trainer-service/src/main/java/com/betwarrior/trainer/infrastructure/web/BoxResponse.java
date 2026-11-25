package com.betwarrior.trainer.infrastructure.web;

import com.betwarrior.trainer.application.usecase.Page;
import com.betwarrior.trainer.domain.pokemon.PokemonInstance;
import com.betwarrior.trainer.domain.trainer.Location;
import java.util.List;

record BoxResponse(List<PokemonResponse> items, int page, int size, long totalItems, int totalPages) {

    static BoxResponse from(Page<PokemonInstance> page) {
        List<PokemonResponse> items = page.items().stream()
                .map(pokemon -> PokemonResponse.from(pokemon, Location.box()))
                .toList();
        return new BoxResponse(items, page.number(), page.size(), page.totalItems(), page.totalPages());
    }
}
