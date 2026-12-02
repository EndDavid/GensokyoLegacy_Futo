package net.minecraftforge.items;

import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Static helpers from Forge's item handler utilities. Only the operations the port uses are
 * provided; the semantics (remainder returned, stacking across slots) follow Forge.
 */
public final class ItemHandlerHelper {

	private ItemHandlerHelper() {
	}

	public static boolean canItemStacksStack(ItemStack a, ItemStack b) {
		if (a.isEmpty() || !ItemStack.isSameItem(a, b)) return false;
		return ItemStack.isSameItemSameTags(a, b);
	}

	public static ItemStack insertItem(IItemHandler dest, ItemStack stack, boolean simulate) {
		if (dest == null || stack.isEmpty()) return stack;
		for (int i = 0; i < dest.getSlots(); i++) {
			stack = dest.insertItem(i, stack, simulate);
			if (stack.isEmpty()) return ItemStack.EMPTY;
		}
		return stack;
	}

	/** Like {@link #insertItem} but fills partial stacks first, then empty slots. */
	public static ItemStack insertItemStacked(IItemHandler inventory, ItemStack stack, boolean simulate) {
		if (inventory == null || stack.isEmpty()) return stack;
		if (!stack.isStackable()) return insertItem(inventory, stack, simulate);

		for (int i = 0; i < inventory.getSlots(); i++) {
			ItemStack existing = inventory.getStackInSlot(i);
			if (!existing.isEmpty() && canItemStacksStack(stack, existing)) {
				stack = inventory.insertItem(i, stack, simulate);
				if (stack.isEmpty()) return ItemStack.EMPTY;
			}
		}
		for (int i = 0; i < inventory.getSlots(); i++) {
			if (inventory.getStackInSlot(i).isEmpty()) {
				stack = inventory.insertItem(i, stack, simulate);
				if (stack.isEmpty()) return ItemStack.EMPTY;
			}
		}
		return stack;
	}

	/**
	 * Comparator output for a handler, mirroring vanilla's container rule: full stacks count 1,
	 * partially filled stacks scale by fill ratio.
	 */
	public static int calcRedstoneFromInventory(IItemHandler inv) {
		if (inv == null) return 0;
		int slots = inv.getSlots();
		if (slots == 0) return 0;
		float fill = 0;
		for (int i = 0; i < slots; i++) {
			ItemStack stack = inv.getStackInSlot(i);
			if (stack.isEmpty()) continue;
			int limit = Math.min(inv.getSlotLimit(i), stack.getMaxStackSize());
			if (limit <= 0) continue;
			fill += (float) stack.getCount() / limit;
		}
		fill /= slots;
		return Mth.floor(fill * 14) + (fill > 0 ? 1 : 0);
	}

}
