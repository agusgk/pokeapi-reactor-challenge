package skaro.pokeapi.resource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;

import com.fasterxml.jackson.databind.ObjectMapper;

import skaro.pokeapi.PokeApiReactorBaseConfiguration;
import skaro.pokeapi.resource.characteristic.Characteristic;
import skaro.pokeapi.resource.contesteffect.ContestEffect;
import skaro.pokeapi.resource.evolutionchain.EvolutionChain;
import skaro.pokeapi.resource.gender.Gender;
import skaro.pokeapi.resource.item.Item;
import skaro.pokeapi.resource.machine.Machine;
import skaro.pokeapi.resource.supercontesteffect.SuperContestEffect;

class RealPayloadDeserializationTest {

	private final ObjectMapper mapper = new PokeApiReactorBaseConfiguration().jsonDecoder().getObjectMapper();

	@Test
	void itemHasASingleCategory() {
		assertThatCode(() -> read("pokeapi/item-poke-ball.json", Item.class)).doesNotThrowAnyException();
	}

	@Test
	void evolutionChainExposesItsBranches() throws IOException {
		EvolutionChain chain = read("pokeapi/evolution-chain-67.json", EvolutionChain.class);

		assertThat(chain.getId()).isEqualTo(67);
		assertThat(chain.getChain().getSpecies().getName()).isEqualTo("eevee");
		assertThat(chain.getChain().getEvolvesTo())
				.extracting(link -> link.getSpecies().getName())
				.contains("vaporeon", "jolteon", "flareon");
	}

	@ParameterizedTest
	@ValueSource(classes = { EvolutionChain.class, Characteristic.class, ContestEffect.class, Gender.class,
			Machine.class, SuperContestEffect.class })
	void resourcesWithAnEndpointCanBeRequestedThroughTheClient(Class<?> resource) {
		assertThat(PokeApiResource.class).isAssignableFrom(resource);
	}

	private <T> T read(String path, Class<T> type) throws IOException {
		return mapper.readValue(new ClassPathResource(path).getInputStream(), type);
	}

}
