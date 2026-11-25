package skaro.pokeapi;

import java.net.URI;

import jakarta.validation.constraints.NotNull;

import org.springframework.validation.annotation.Validated;

@Validated
public class PokeApiConfigurationProperties {

	@NotNull
	private URI baseUri;
	private int maxBytesToBuffer = 2_000_000;

	public URI getBaseUri() {
		return baseUri;
	}

	public void setBaseUri(URI baseUri) {
		this.baseUri = baseUri;
	}

	public int getMaxBytesToBuffer() {
		return maxBytesToBuffer;
	}

	public void setMaxBytesToBuffer(int maxBytesToBuffer) {
		this.maxBytesToBuffer = maxBytesToBuffer;
	}
	
}
