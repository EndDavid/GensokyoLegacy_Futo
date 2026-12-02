package net.minecraftforge.common.crafting.conditions;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagManager;

/** What a condition is evaluated against: the loaded registries and tags. */
public final class ConditionContext implements ICondition.IContext {

	private final RegistryAccess registryAccess;
	private final TagManager tagManager;

	public ConditionContext(RegistryAccess registryAccess, TagManager tagManager) {
		this.registryAccess = registryAccess;
		this.tagManager = tagManager;
	}

	public RegistryAccess getRegistryAccess() {
		return registryAccess;
	}

	public TagManager getTagManager() {
		return tagManager;
	}

	@Override
	public <T> java.util.Map<ResourceLocation, T> getTag(
			net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> key,
			net.minecraft.tags.TagKey<T> tag) {
		return java.util.Map.of();
	}

	@Override
	public <T> java.util.Collection<T> getTagValues(
			net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> key,
			net.minecraft.tags.TagKey<T> tag) {
		return java.util.List.of();
	}

	@Override
	public <T> java.util.Optional<net.minecraft.core.Holder.Reference<T>> getElement(
			net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> registry,
			net.minecraft.resources.ResourceKey<T> key) {
		return registryAccess.registryOrThrow(registry).getHolder(key);
	}

}
