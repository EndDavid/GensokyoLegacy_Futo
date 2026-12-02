package net.minecraftforge.common.crafting;

import com.google.gson.JsonObject;
import net.minecraft.world.item.ItemStack;

/**
 * Forge's recipe-crafting helper. The item-from-JSON logic is the same one Porting Lib ports,
 * so this forwards to it rather than duplicating the parser.
 */
public final class CraftingHelper {

	/** Ingredient serialisers by id; Forge kept the same registry for the loader to look up. */
	public static final java.util.Map<net.minecraft.resources.ResourceLocation, IIngredientSerializer<?>>
			INGREDIENTS = new java.util.LinkedHashMap<>();

	/** Condition serialisers by id. */
	public static final java.util.Map<net.minecraft.resources.ResourceLocation,
			net.minecraftforge.common.crafting.conditions.IConditionSerializer<?>> CONDITIONS =
			new java.util.LinkedHashMap<>();

	private CraftingHelper() {
	}

	public static void register(net.minecraft.resources.ResourceLocation id,
								IIngredientSerializer<? extends net.minecraft.world.item.crafting.Ingredient> serializer) {
		INGREDIENTS.put(id, serializer);
	}

	/** Serialises a list of conditions into the JSON array recipes carry under {@code conditions}. */
	public static com.google.gson.JsonArray serialize(
			net.minecraftforge.common.crafting.conditions.ICondition... conditions) {
		com.google.gson.JsonArray array = new com.google.gson.JsonArray();
		for (var condition : conditions) array.add(condition.toJson());
		return array;
	}

	public static void register(net.minecraftforge.common.crafting.conditions.IConditionSerializer<?> serializer) {
		CONDITIONS.put(serializer.getID(), serializer);
	}

	public static ItemStack getItemStack(JsonObject json, boolean readNbt, boolean disallowOversized) {
		return io.github.fabricators_of_create.porting_lib.util.CraftingHelper
				.getItemStack(json, readNbt, disallowOversized);
	}

	public static ItemStack getItemStack(JsonObject json, boolean readNbt) {
		return io.github.fabricators_of_create.porting_lib.util.CraftingHelper.getItemStack(json, readNbt);
	}

}
