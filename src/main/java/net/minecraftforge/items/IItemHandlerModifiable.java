package net.minecraftforge.items;

import net.minecraft.world.item.ItemStack;

/** An {@link IItemHandler} whose slots can be written directly. */
public interface IItemHandlerModifiable extends IItemHandler {

	void setStackInSlot(int slot, ItemStack stack);

}
