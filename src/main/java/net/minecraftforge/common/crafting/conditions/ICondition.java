package net.minecraftforge.common.crafting.conditions;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

/**
 * Forge's recipe/advancement condition. Forge evaluated these while loading JSON; Fabric has no
 * equivalent hook, so the port keeps the types for code that builds conditional recipes, and
 * {@link #test} is only meaningful when a caller runs it.
 */
public interface ICondition {

	ResourceLocation getID();

	/**
	 * The serializer for this condition. Conditions produced by the mod keep the serializer in the
	 * registry table ({@link net.minecraftforge.common.crafting.CraftingHelper#CONDITIONS}) rather
	 * than on the instance, so the default looks it up by id; {@code null} when unregistered.
	 */
	@javax.annotation.Nullable
	default IConditionSerializer<?> getSerializer() {
		return net.minecraftforge.common.crafting.CraftingHelper.CONDITIONS.get(getID());
	}

	default JsonObject toJson() {
		JsonObject json = new JsonObject();
		json.addProperty("type", getID().toString());
		IConditionSerializer<?> serializer = getSerializer();
		if (serializer != null) {
			@SuppressWarnings({"unchecked", "rawtypes"})
			var raw = (IConditionSerializer) serializer;
			raw.write(json, this);
		}
		return json;
	}

	boolean test(IContext context);

	/**
	 * What a condition is evaluated against. Forge nested it here; the concrete implementation is
	 * {@link ConditionContext}.
	 */
	interface IContext {

		net.minecraft.core.RegistryAccess getRegistryAccess();

		<T> java.util.Map<ResourceLocation, T> getTag(
				net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> key,
				net.minecraft.tags.TagKey<T> tag);

		<T> java.util.Collection<T> getTagValues(
				net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> key,
				net.minecraft.tags.TagKey<T> tag);

		<T> java.util.Optional<net.minecraft.core.Holder.Reference<T>> getElement(
				net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> registry,
				net.minecraft.resources.ResourceKey<T> key);

	}

}
