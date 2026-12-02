package net.minecraftforge.items.wrapper;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * Adapts a vanilla {@link Container} (chests, furnaces, player inventory) to the item handler
 * view. Mirrors Forge's wrapper, including the "insert merges into the same slot first" rule.
 */
public class InvWrapper implements IItemHandlerModifiable {

	private final Container inventory;
	private final int minSlot;
	private final int maxSlot;

	public InvWrapper(Container inventory) {
		this(inventory, 0, inventory.getContainerSize());
	}

	protected InvWrapper(Container inventory, int minSlot, int maxSlot) {
		this.inventory = inventory;
		this.minSlot = minSlot;
		this.maxSlot = Math.min(maxSlot, inventory.getContainerSize());
	}

	@Override
	public int getSlots() {
		return maxSlot - minSlot;
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return inventory.getItem(minSlot + slot);
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
		inventory.setItem(minSlot + slot, stack);
		inventory.setChanged();
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack existing = inventory.getItem(minSlot + slot);
		int limit = Math.min(inventory.getMaxStackSize(), stack.getMaxStackSize());

		if (!existing.isEmpty()) {
			if (!ItemHandlerHelper.canItemStacksStack(stack, existing)) return stack;
			limit -= existing.getCount();
		}
		if (limit <= 0) return stack;
		if (!inventory.canPlaceItem(minSlot + slot, stack)) return stack;

		boolean reachedLimit = stack.getCount() > limit;
		if (!simulate) {
			if (existing.isEmpty()) {
				inventory.setItem(minSlot + slot, reachedLimit ? stack.copyWithCount(limit) : stack.copy());
			} else {
				existing.grow(reachedLimit ? limit : stack.getCount());
			}
			inventory.setChanged();
		}
		return reachedLimit ? stack.copyWithCount(stack.getCount() - limit) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (amount <= 0) return ItemStack.EMPTY;
		ItemStack existing = inventory.getItem(minSlot + slot);
		if (existing.isEmpty()) return ItemStack.EMPTY;
		int toExtract = Math.min(amount, existing.getMaxStackSize());
		if (existing.getCount() <= toExtract) {
			if (!simulate) {
				inventory.setItem(minSlot + slot, ItemStack.EMPTY);
				inventory.setChanged();
				return existing;
			}
			return existing.copy();
		}
		if (!simulate) {
			inventory.setItem(minSlot + slot, existing.copyWithCount(existing.getCount() - toExtract));
			inventory.setChanged();
		}
		return existing.copyWithCount(toExtract);
	}

	@Override
	public int getSlotLimit(int slot) {
		return Math.min(inventory.getMaxStackSize(), 64);
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return inventory.canPlaceItem(minSlot + slot, stack);
	}

	public Container getInventory() {
		return inventory;
	}

}
