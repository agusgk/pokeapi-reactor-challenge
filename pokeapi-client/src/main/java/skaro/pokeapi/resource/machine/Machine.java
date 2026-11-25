package skaro.pokeapi.resource.machine;

import com.fasterxml.jackson.annotation.JsonIgnore;

import skaro.pokeapi.resource.NamedApiResource;
import skaro.pokeapi.resource.PokeApiResource;
import skaro.pokeapi.resource.item.Item;
import skaro.pokeapi.resource.move.Move;
import skaro.pokeapi.resource.versiongroup.VersionGroup;

public class Machine implements PokeApiResource {

	private Integer id;
	private NamedApiResource<Item> item;
	private NamedApiResource<Move> move;
	private NamedApiResource<VersionGroup> versionGroup;
	
	@Override
	public Integer getId() {
		return id;
	}
	public void setId(Integer id) {
		this.id = id;
	}
	public NamedApiResource<Item> getItem() {
		return item;
	}
	public void setItem(NamedApiResource<Item> item) {
		this.item = item;
	}
	public NamedApiResource<Move> getMove() {
		return move;
	}
	public void setMove(NamedApiResource<Move> move) {
		this.move = move;
	}
	public NamedApiResource<VersionGroup> getVersionGroup() {
		return versionGroup;
	}
	public void setVersionGroup(NamedApiResource<VersionGroup> versionGroup) {
		this.versionGroup = versionGroup;
	}
	@Override
	@JsonIgnore
	public String getName() {
		return "";
	}

}
