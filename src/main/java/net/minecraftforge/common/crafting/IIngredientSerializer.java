package net.minecraftforge.common.crafting;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Forge's ingredient codec: read/write one ingredient type. Vanilla 1.20.1 has no per-ingredient
 * serializer registry, so this interface is the contract the mod's custom ingredients use.
 */
public interface IIngredientSerializer<T extends Ingredient> {

	T parse(FriendlyByteBuf buffer);

	T parse(JsonObject json);

	void write(FriendlyByteBuf buffer, T ingredient);

	default JsonObject write(T ingredient) {
		return new JsonObject();
	}

}
