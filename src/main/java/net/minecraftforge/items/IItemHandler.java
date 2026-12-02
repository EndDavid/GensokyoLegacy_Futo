package net.minecraftforge.items;

import net.minecraft.world.item.ItemStack;

/**
 * Forge's slot-addressed item inventory. Fabric's transfer API is transaction/Resource based,
 * but the mod's containers, wrappers and the alchemy pot all speak this interface, so it is
 * ported as-is and bridges to Fabric only where a vanilla container is involved.
 */
public interface IItemHandler {

	int getSlots();

	ItemStack getStackInSlot(int slot);

	/** Inserts and returns the remainder that did not fit. */
	ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

	ItemStack extractItem(int slot, int amount, boolean simulate);

	int getSlotLimit(int slot);

	boolean isItemValid(int slot, ItemStack stack);

}
