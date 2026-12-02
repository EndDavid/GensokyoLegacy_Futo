package net.minecraftforge.common.crafting.conditions;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

/** Reads/writes one condition type from recipe JSON. */
public interface IConditionSerializer<T extends ICondition> {

	void write(JsonObject json, T value);

	T read(JsonObject json);

	ResourceLocation getID();

}
