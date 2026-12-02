package dev.xkmc.gensokyolegacy.compat.trinkets;

import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketComponent;
import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Trinkets glue: the three slot names this mod uses, and a flat view over a wearer's trinket
 * inventories.
 *
 * <p>Upstream reached Curios through {@code CuriosApi.getCuriosInventory(...).getStacksHandler("head")}
 * and friends. Trinkets exposes the same idea as a group -> slot -> inventory map, so "all equipped
 * trinkets" is one nested loop and the rest is filtering.
 */
public final class GLTrinkets {

	/** Trinkets' built-in slot names (see {@code data/trinkets/slots/*}/{@code group.json}). */
	public static final String HAT = "hat";
	public static final String BACK = "back";
	public static final String RING = "ring";
	public static final String FACE = "face";

	private GLTrinkets() {
	}

	/** Every non-empty stack in the entity's trinket slots, in slot order. */
	public static List<ItemStack> equipped(LivingEntity entity) {
		List<ItemStack> ans = new ArrayList<>();
		TrinketsApi.getTrinketComponent(entity).ifPresent(component -> collect(component, ans));
		return ans;
	}

	private static void collect(TrinketComponent component, List<ItemStack> out) {
		for (var group : component.getInventory().values())
			for (var inventory : group.values())
				for (int i = 0; i < inventory.getContainerSize(); i++) {
					ItemStack stack = inventory.getItem(i);
					if (!stack.isEmpty()) out.add(stack);
				}
	}

	public static boolean hasItem(LivingEntity entity, Item item) {
		return TrinketsApi.getTrinketComponent(entity)
				.map(component -> component.isEquipped(stack -> stack.is(item)))
				.orElse(false);
	}

	public static Optional<ItemStack> firstOf(LivingEntity entity, java.util.function.Predicate<ItemStack> filter) {
		for (ItemStack stack : equipped(entity))
			if (filter.test(stack)) return Optional.of(stack);
		return Optional.empty();
	}

	/** The slot name a stack currently sits in, or an empty string when it is not worn. */
	public static String slotOf(ItemStack stack, SlotReference slot) {
		return slot.inventory().getSlotType().getName();
	}

	/** Trinket slots have no {@link EquipmentSlot}; the attribute modifiers are keyed by this. */
	public static EquipmentSlot toEquipmentSlot(String slotName) {
		return switch (slotName) {
			case HAT -> EquipmentSlot.HEAD;
			case BACK -> EquipmentSlot.CHEST;
			default -> EquipmentSlot.MAINHAND;
		};
	}

	/** Registers one item type as a trinket; Trinkets only checks its own map, not the interface. */
	public static void register(Item item) {
		TrinketsApi.registerTrinket(item, (Trinket) item);
	}

}
