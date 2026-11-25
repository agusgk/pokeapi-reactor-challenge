package skaro.pokeapi.client;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import skaro.pokeapi.cache.ReactiveCacheManagerCacheFacade;
import skaro.pokeapi.query.PageQuery;
import skaro.pokeapi.resource.NamedApiResource;
import skaro.pokeapi.resource.NamedApiResourceList;
import skaro.pokeapi.resource.PokeApiResource;
import skaro.pokeapi.resource.ability.Ability;
import skaro.pokeapi.resource.berry.Berry;

class ReactiveCachingPokeApiClientListCacheTest {

	private final PokeApiEntityFactory entityFactory = mock(PokeApiEntityFactory.class);
	private final PokeApiClient client = new ReactiveCachingPokeApiClient(entityFactory,
			new ReactiveCacheManagerCacheFacade(new ConcurrentMapCacheManager()));

	@Test
	void listsOfDifferentResourcesDoNotShareCacheEntries() {
		when(entityFactory.getBaseResource(Ability.class)).thenReturn(Mono.just(listOf("stench")));
		when(entityFactory.getBaseResource(Berry.class)).thenReturn(Mono.just(listOf("cheri")));

		client.getResource(Ability.class).block();

		StepVerifier.create(client.getResource(Berry.class).map(this::firstName))
				.expectNext("cheri")
				.verifyComplete();
	}

	@Test
	void pagesOfDifferentResourcesDoNotShareCacheEntries() {
		PageQuery query = new PageQuery(20, 0);
		when(entityFactory.getBaseResource(Ability.class, query)).thenReturn(Mono.just(listOf("stench")));
		when(entityFactory.getBaseResource(Berry.class, query)).thenReturn(Mono.just(listOf("cheri")));

		client.getResource(Ability.class, query).block();

		StepVerifier.create(client.getResource(Berry.class, query).map(this::firstName))
				.expectNext("cheri")
				.verifyComplete();
	}

	private String firstName(NamedApiResourceList<?> list) {
		return list.getResults().get(0).getName();
	}

	private <T extends PokeApiResource> NamedApiResourceList<T> listOf(String name) {
		NamedApiResource<T> resource = new NamedApiResource<>();
		resource.setName(name);
		NamedApiResourceList<T> list = new NamedApiResourceList<>();
		list.setResults(List.of(resource));
		return list;
	}

}
