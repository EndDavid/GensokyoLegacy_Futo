package net.minecraftforge.items.wrapper;

import net.minecraft.world.entity.player.Inventory;

/**
 * The player's main inventory (36 slots), matching Forge: armour and off-hand are excluded
 * because they have their own handlers.
 */
public class PlayerInvWrapper extends InvWrapper {

	public PlayerInvWrapper(Inventory inventory) {
		super(inventory, 0, 36);
	}

}
