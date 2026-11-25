package skaro.pokeapi.client;

import java.util.Collections;
import java.util.Map;

import skaro.pokeapi.resource.PokeApiResource;

public class MapEndpointRegistry implements PokeApiEndpointRegistry {

	private Map<Class<? extends PokeApiResource>, String> endpoints;

	public MapEndpointRegistry(Map<Class<? extends PokeApiResource>, String> endpoints) {
		this.endpoints = Collections.unmodifiableMap(endpoints);
	}

	@Override
	public <T extends PokeApiResource> String getEndpoint(Class<T> resource) {
		return endpoints.get(resource);
	}

}
