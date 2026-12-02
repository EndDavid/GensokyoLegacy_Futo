package net.minecraftforge.event;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/** Fired when an item is placed in an anvil, letting mods rewrite the result and cost. */
@Cancelable
public class AnvilUpdateEvent extends Event {

	private final ItemStack left;
	private final ItemStack right;
	private final String name;
	private ItemStack output;
	private int cost;
	private int materialCost;

	public AnvilUpdateEvent(ItemStack left, ItemStack right, String name, int cost, Player player) {
		this.left = left;
		this.right = right;
		this.name = name;
		this.output = ItemStack.EMPTY;
		this.cost = cost;
		this.materialCost = 1;
	}

	public ItemStack getLeft() {
		return left;
	}

	public ItemStack getRight() {
		return right;
	}

	public String getName() {
		return name;
	}

	public ItemStack getOutput() {
		return output;
	}

	public void setOutput(ItemStack output) {
		this.output = output;
	}

	public int getCost() {
		return cost;
	}

	public void setCost(int cost) {
		this.cost = cost;
	}

	public int getMaterialCost() {
		return materialCost;
	}

	public void setMaterialCost(int materialCost) {
		this.materialCost = materialCost;
	}

}
