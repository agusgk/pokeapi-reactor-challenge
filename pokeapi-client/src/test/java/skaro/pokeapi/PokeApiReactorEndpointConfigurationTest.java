package skaro.pokeapi;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import com.fasterxml.jackson.databind.ObjectMapper;

import skaro.pokeapi.client.PokeApiEndpointRegistry;
import skaro.pokeapi.resource.pokemon.Pokemon;
import skaro.pokeapi.resource.region.Region;

class PokeApiReactorEndpointConfigurationTest {

	private final PokeApiEndpointRegistry registry = new PokeApiReactorEndpointConfiguration().endpointRegistry();

	@Test
	void regionIsServedByTheRegionEndpoint() throws IOException {
		assertThat(pokeApiEndpoints()).contains(registry.getEndpoint(Region.class));
		assertThat(registry.getEndpoint(Region.class)).isEqualTo("region");
	}

	@Test
	void pokemonIsServedByThePokemonEndpoint() throws IOException {
		assertThat(pokeApiEndpoints()).contains(registry.getEndpoint(Pokemon.class));
	}

	private Set<String> pokeApiEndpoints() throws IOException {
		Set<String> endpoints = new TreeSet<>();
		new ObjectMapper().readTree(new ClassPathResource("pokeapi/index.json").getInputStream())
				.fieldNames()
				.forEachRemaining(endpoints::add);
		return endpoints;
	}

}
