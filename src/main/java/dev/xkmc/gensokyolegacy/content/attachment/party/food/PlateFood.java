package dev.xkmc.gensokyolegacy.content.attachment.party.food;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A Kaleidoscope Cookery plate or platter: a stack of one named food.
 *
 * <p>A plate looks like a container and is not one — the mod keeps the serving items in a public
 * registry table rather than on the block. Plates only exist in newer Cookery builds, so the whole
 * class is reflective and {@link #available()} decides whether it is registered at all; an older
 * build simply does not get this handler.
 *
 * @see "doc/design/party/food_mods.md"
 */
public class PlateFood extends AbstractCountdownFood {

	private static final String BLOCK_CLASS =
			"com.github.ysbbbbbb.kaleidoscopecookery.block.decoration.PlateBlock";
	private static final String REGISTRY_CLASS =
			"com.github.ysbbbbbb.kaleidoscopecookery.init.registry.PlateRegistry";

	private static Boolean present;

	/** Whether the installed Cookery build has plates at all. */
	public static boolean available() {
		if (present == null) {
			try {
				Class.forName(BLOCK_CLASS);
				present = true;
			} catch (Throwable t) {
				present = false;
			}
		}
		return present;
	}

	@Override
	public boolean handles(Block block) {
		return available() && isPlate(block.getClass());
	}

	private static boolean isPlate(Class<?> cls) {
		for (var c = cls; c != null; c = c.getSuperclass()) {
			if (c.getName().equals(BLOCK_CLASS)) return true;
		}
		return false;
	}

	/**
	 * The first of the plate's serving items that carries food — a loop rather than a
	 * {@code getFirst}, so a plate whose items are not all food still resolves.
	 */
	@Override
	public ItemStack serving(BlockState state) {
		try {
			Class<?> registry = Class.forName(REGISTRY_CLASS);
			Field field = registry.getField("PLATE_DATA_MAP");
			Object raw = field.get(null);
			if (!(raw instanceof Map<?, ?> map)) return ItemStack.EMPTY;
			Object data = map.get(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
			if (data == null) return ItemStack.EMPTY;
			Method getter = data.getClass().getMethod("getServingItems");
			if (!(getter.invoke(data) instanceof List<?> list)) return ItemStack.EMPTY;
			for (var entry : list) {
				if (!(entry instanceof Supplier<?> supplier)) continue;
				if (!(supplier.get() instanceof Item item)) continue;
				ItemStack stack = new ItemStack(item);
				if (Servings.of(stack) != null) return stack;
			}
		} catch (Throwable ignored) {
		}
		return ItemStack.EMPTY;
	}

}
