package skaro.pokeapi;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import reactor.netty.http.client.HttpClient;
import reactor.test.StepVerifier;
import skaro.pokeapi.client.PokeApiClient;
import skaro.pokeapi.resource.pokemon.Pokemon;

class PokeApiReactorBaseConfigurationTest {

	private static final int MEW_PAYLOAD_BYTES = 743_004;

	private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
			.withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class,
					ValidationAutoConfiguration.class))
			.withBean(HttpClient.class, HttpClient::create)
			.withUserConfiguration(PokeApiReactorNonCachingConfiguration.class);

	@Test
	void missingBaseUriIsReportedAsAConfigurationError() {
		contextRunner.run(context -> assertThat(context).getFailure()
				.hasRootCauseInstanceOf(BindValidationException.class)
				.hasStackTraceContaining("baseUri"));
	}

	@Test
	void defaultBufferFitsTheLargestPokemonPayload() throws IOException {
		try (MockWebServer server = new MockWebServer()) {
			server.enqueue(new MockResponse()
					.setBody("{\"name\":\"mew\",\"ignored\":\"%s\"}".formatted("x".repeat(MEW_PAYLOAD_BYTES)))
					.addHeader("Content-Type", "application/json"));
			server.start();

			contextRunner.withPropertyValues("skaro.pokeapi.base-uri=" + server.url("/"))
					.run(context -> StepVerifier
							.create(context.getBean(PokeApiClient.class).getResource(Pokemon.class, "mew"))
							.expectNextMatches(pokemon -> "mew".equals(pokemon.getName()))
							.verifyComplete());
		}
	}

}
