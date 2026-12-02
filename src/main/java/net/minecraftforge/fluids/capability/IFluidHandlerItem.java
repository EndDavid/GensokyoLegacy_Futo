package net.minecraftforge.fluids.capability;

import net.minecraft.world.item.ItemStack;

/**
 * A fluid handler backed by an item (bucket, bottle, custom container). The extra method
 * reports what is left of the item after a transfer.
 */
public interface IFluidHandlerItem extends IFluidHandler {

	ItemStack getContainer();

}
