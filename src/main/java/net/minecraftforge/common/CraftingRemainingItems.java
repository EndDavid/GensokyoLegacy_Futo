package net.minecraftforge.common;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Forge's "what is left in the crafting grid after using this item" hook
 * ({@code ItemStack#getCraftingRemainingItem}), which vanilla 1.20.1 does not have — it only
 * arrived as the data-driven {@code crafting_remaining_item} recipe field in 1.20.5.
 *
 * <p>The mapping is a plain table because that is all the mod needs: the alchemy pot asks it when
 * consuming an ingredient, and the bottle-like items register their container at setup.
 */
public final class CraftingRemainingItems {

	private static final Map<Item, Item> MAP = new LinkedHashMap<>();

	private CraftingRemainingItems() {
	}

	public static void register(Item item, Item remaining) {
		MAP.put(item, remaining);
	}

	public static boolean has(ItemStack stack) {
		return !stack.isEmpty() && MAP.containsKey(stack.getItem());
	}

	/** An empty stack when the item leaves nothing behind. */
	public static ItemStack get(ItemStack stack) {
		Item remaining = stack.isEmpty() ? null : MAP.get(stack.getItem());
		return remaining == null ? ItemStack.EMPTY : new ItemStack(remaining);
	}

}
