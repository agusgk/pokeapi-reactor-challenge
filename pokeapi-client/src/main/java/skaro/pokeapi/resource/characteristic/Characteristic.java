package skaro.pokeapi.resource.characteristic;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import skaro.pokeapi.resource.PokeApiResource;

public class Characteristic implements PokeApiResource {

	private Integer id;
	private Integer geneModulo;
	private List<Integer> possibleValues;
	
	@Override
	public Integer getId() {
		return id;
	}
	public void setId(Integer id) {
		this.id = id;
	}
	public Integer getGeneModulo() {
		return geneModulo;
	}
	public void setGeneModulo(Integer geneModulo) {
		this.geneModulo = geneModulo;
	}
	public List<Integer> getPossibleValues() {
		return possibleValues;
	}
	public void setPossibleValues(List<Integer> possibleValues) {
		this.possibleValues = possibleValues;
	}
	@Override
	@JsonIgnore
	public String getName() {
		return "";
	}

}
