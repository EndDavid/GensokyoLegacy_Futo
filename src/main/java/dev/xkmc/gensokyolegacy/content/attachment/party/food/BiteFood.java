package dev.xkmc.gensokyolegacy.content.attachment.party.food;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * A Kaleidoscope Cookery dish: a placed block eaten one bite at a time.
 *
 * <p>Not an {@link AbstractCountdownFood}: the mod stops counting at the maximum and leaves an
 * emptied block standing, so serves are {@code maxBites - bites}. Cookery has no item for a single
 * bite; the food lives in the mod's own public registry table, whose accessor differs between the
 * Fabric builds ({@code blockFood()} in newer ones, absent in 1.0.x), hence reflection.
 *
 * @see "doc/design/party/food_mods.md"
 */
public class BiteFood implements BlockFoodHandler {

	private static final String BLOCK_CLASS =
			"com.github.ysbbbbbb.kaleidoscopecookery.block.food.FoodBiteBlock";
	private static final String REGISTRY_CLASS =
			"com.github.ysbbbbbb.kaleidoscopecookery.init.registry.FoodBiteRegistry";

	private static Boolean present;

	/** Whether the installed Cookery build has bite blocks at all. */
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
		return available() && isBite(block.getClass());
	}

	private static boolean isBite(Class<?> cls) {
		for (var c = cls; c != null; c = c.getSuperclass()) {
			if (c.getName().equals(BLOCK_CLASS)) return true;
		}
		return false;
	}

	@Nullable
	private static IntegerProperty bitesProperty(Block block) {
		try {
			Method m = block.getClass().getMethod("getBites");
			return (IntegerProperty) m.invoke(block);
		} catch (Throwable t) {
			return null;
		}
	}

	private static int maxBites(Block block) {
		try {
			Method m = block.getClass().getMethod("getMaxBites");
			return (int) m.invoke(block);
		} catch (Throwable t) {
			return 0;
		}
	}

	@Override
	public int serves(BlockState state) {
		var bites = bitesProperty(state.getBlock());
		if (bites == null || !state.hasProperty(bites)) return 0;
		return Math.max(0, maxBites(state.getBlock()) - state.getValue(bites));
	}

	@Override
	@Nullable
	public FoodProperties food(BlockState state) {
		var data = foodData(state.getBlock());
		if (data == null) return null;
		for (var name : new String[]{"blockFood"}) {
			try {
				Method m = data.getClass().getMethod(name);
				return (FoodProperties) m.invoke(data);
			} catch (Throwable ignored) {
			}
		}
		// 1.0.x has no per-bite food: fall back to the dish item's own food
		var serving = serving(state);
		return Servings.of(serving);
	}

	@Nullable
	private static Object foodData(Block block) {
		try {
			Class<?> registry = Class.forName(REGISTRY_CLASS);
			Field field = registry.getField("FOOD_DATA_MAP");
			Object map = field.get(null);
			if (!(map instanceof Map<?, ?> data)) return null;
			return data.get(BuiltInRegistries.BLOCK.getKey(block));
		} catch (Throwable t) {
			return null;
		}
	}

	@Override
	public int consume(Level level, BlockPos pos, BlockState state) {
		var bites = bitesProperty(state.getBlock());
		if (bites == null || !state.hasProperty(bites) || serves(state) <= 1) {
			// Cookery leaves an emptied dish standing; we remove it
			level.destroyBlock(pos, false);
			return 0;
		}
		level.setBlock(pos, state.setValue(bites, state.getValue(bites) + 1), 3);
		return serves(state) - 1;
	}

}
