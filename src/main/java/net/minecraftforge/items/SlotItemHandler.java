package net.minecraftforge.items;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A menu slot backed by an {@link IItemHandler} instead of a {@link Container}.
 * Forge's version also forwards {@code setChanged}; vanilla menus just re-read the stack.
 */
public class SlotItemHandler extends Slot {

	private final IItemHandler itemHandler;
	private final int index;

	/** Forge exposed the backing handler; NeoForge's copy-slot subclass needs it. */
	public IItemHandler getItemHandler() {
		return itemHandler;
	}

	public SlotItemHandler(IItemHandler itemHandler, int index, int xPosition, int yPosition) {
		super(EmptyContainer.INSTANCE, index, xPosition, yPosition);
		this.itemHandler = itemHandler;
		this.index = index;
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		if (stack.isEmpty()) return false;
		return itemHandler.isItemValid(index, stack);
	}

	@Override
	public ItemStack getItem() {
		return itemHandler.getStackInSlot(index);
	}

	@Override
	public void set(ItemStack stack) {
		if (itemHandler instanceof IItemHandlerModifiable modifiable)
			modifiable.setStackInSlot(index, stack);
	}

	@Override
	public void setChanged() {
	}

	@Override
	public int getMaxStackSize() {
		return itemHandler.getSlotLimit(index);
	}

	@Override
	public int getMaxStackSize(ItemStack stack) {
		return Math.min(getMaxStackSize(), stack.getMaxStackSize());
	}

	@Override
	public ItemStack remove(int amount) {
		return itemHandler.extractItem(index, amount, false);
	}

	@Override
	public boolean hasItem() {
		return !getItem().isEmpty();
	}

	@Override
	public boolean isActive() {
		return true;
	}

	/** Placeholder container: the slot never reads it, but {@link Slot} requires one. */
	private static final class EmptyContainer implements Container {

		static final EmptyContainer INSTANCE = new EmptyContainer();

		@Override
		public int getContainerSize() {
			return 0;
		}

		@Override
		public boolean isEmpty() {
			return true;
		}

		@Override
		public ItemStack getItem(int slot) {
			return ItemStack.EMPTY;
		}

		@Override
		public ItemStack removeItem(int slot, int amount) {
			return ItemStack.EMPTY;
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			return ItemStack.EMPTY;
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
		}

		@Override
		public void setChanged() {
		}

		@Override
		public boolean stillValid(Player player) {
			return true;
		}

		@Override
		public void clearContent() {
		}

	}

}
