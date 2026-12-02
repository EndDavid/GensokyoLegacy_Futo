package net.minecraftforge.items;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * NBT-backed handler, the workhorse of Forge inventories. Serialized shape matches Forge's
 * ({@code Size} + {@code Items} list with {@code Slot}/{@code id}/{@code Count}/{@code tag}),
 * so existing block-entity NBT keeps loading.
 */
public class ItemStackHandler implements IItemHandlerModifiable {

	private final NonNullList<ItemStack> stacks;
	private final int size;

	public ItemStackHandler() {
		this(1);
	}

	public ItemStackHandler(int size) {
		this.size = size;
		this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
	}

	public ItemStackHandler(NonNullList<ItemStack> stacks) {
		this.stacks = stacks;
		this.size = stacks.size();
	}

	public void setSize(int size) {
		throw new UnsupportedOperationException("size is fixed at construction");
	}

	/** Called after any slot changes; block entities override this to mark dirty. */
	protected void onContentsChanged(int slot) {
	}

	public void setStackInSlot(int slot, ItemStack stack) {
		validateSlotIndex(slot);
		this.stacks.set(slot, stack);
		onContentsChanged(slot);
	}

	@Override
	public int getSlots() {
		return size;
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		validateSlotIndex(slot);
		return stacks.get(slot);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (stack.isEmpty()) return ItemStack.EMPTY;
		validateSlotIndex(slot);
		ItemStack existing = stacks.get(slot);
		int limit = getStackLimit(slot, stack);

		if (!existing.isEmpty()) {
			if (!ItemHandlerHelper.canItemStacksStack(stack, existing)) return stack;
			limit -= existing.getCount();
		}
		if (limit <= 0) return stack;

		boolean reachedLimit = stack.getCount() > limit;
		if (!simulate) {
			if (existing.isEmpty()) {
				stacks.set(slot, reachedLimit ? stack.copyWithCount(limit) : stack.copy());
			} else {
				existing.grow(reachedLimit ? limit : stack.getCount());
			}
			onContentsChanged(slot);
		}
		return reachedLimit ? stack.copyWithCount(stack.getCount() - limit) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (amount == 0) return ItemStack.EMPTY;
		validateSlotIndex(slot);
		ItemStack existing = stacks.get(slot);
		if (existing.isEmpty()) return ItemStack.EMPTY;

		int toExtract = Math.min(amount, existing.getMaxStackSize());
		if (existing.getCount() <= toExtract) {
			if (!simulate) {
				stacks.set(slot, ItemStack.EMPTY);
				onContentsChanged(slot);
				return existing;
			}
			return existing.copy();
		}
		if (!simulate) {
			stacks.set(slot, existing.copyWithCount(existing.getCount() - toExtract));
			onContentsChanged(slot);
		}
		return existing.copyWithCount(toExtract);
	}

	@Override
	public int getSlotLimit(int slot) {
		return 64;
	}

	protected int getStackLimit(int slot, ItemStack stack) {
		return Math.min(getSlotLimit(slot), stack.getMaxStackSize());
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return true;
	}

	public NonNullList<ItemStack> getStacks() {
		return stacks;
	}

	public CompoundTag serializeNBT() {
		ListTag list = new ListTag();
		for (int i = 0; i < size; i++) {
			ItemStack stack = stacks.get(i);
			if (stack.isEmpty()) continue;
			CompoundTag entry = new CompoundTag();
			entry.putByte("Slot", (byte) i);
			stack.save(entry);
			list.add(entry);
		}
		CompoundTag tag = new CompoundTag();
		tag.putInt("Size", size);
		tag.put("Items", list);
		return tag;
	}

	public void deserializeNBT(CompoundTag tag) {
		int storedSize = tag.contains("Size") ? tag.getInt("Size") : size;
		if (storedSize != size)
			throw new IllegalArgumentException("Size mismatch: " + storedSize + " != " + size);
		for (int i = 0; i < size; i++) stacks.set(i, ItemStack.EMPTY);
		ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag entry = list.getCompound(i);
			int slot = entry.getByte("Slot") & 255;
			if (slot < size) stacks.set(slot, ItemStack.of(entry));
		}
		onLoad();
	}

	protected void onLoad() {
	}

	private void validateSlotIndex(int slot) {
		if (slot < 0 || slot >= size)
			throw new RuntimeException("Slot " + slot + " not in valid range - [0," + size + ")");
	}

}
