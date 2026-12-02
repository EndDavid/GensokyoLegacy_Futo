package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Fired when a player picks an item entity up. Forge dispatched it from
 * {@code Player#touch}; the port attaches it through the same bridge as the other player events.
 */
public class EntityItemPickupEvent extends PlayerEvent {

	private final ItemEntity item;
	private final ItemStack stack;

	public EntityItemPickupEvent(Player player, ItemEntity item) {
		super(player);
		this.item = item;
		this.stack = item.getItem();
	}

	public ItemEntity getItem() {
		return item;
	}

	public ItemStack getStack() {
		return stack;
	}

}
