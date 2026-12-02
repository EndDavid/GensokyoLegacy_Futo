package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.function.BiFunction;

/**
 * Forge's builder for a mod-created registry. On Fabric a "new registry" is a private
 * {@link Registry} kept in {@link RegistryManager}, since the built-in registry list is
 * frozen before mods run.
 */
public class RegistryBuilder<T> {

	private ResourceLocation name;
	private ResourceKey<Registry<T>> key;
	private boolean save = true;
	private boolean sync = true;
	private BiFunction<IForgeRegistry<T>, RegistryBuilder<T>, ?> onCreate;

	public RegistryBuilder<T> setName(ResourceLocation name) {
		this.name = name;
		return this;
	}

	@SuppressWarnings("unchecked")
	public RegistryBuilder<T> setType(ResourceKey<? extends Registry<T>> key) {
		this.key = (ResourceKey<Registry<T>>) key;
		return this;
	}

	public RegistryBuilder<T> disableSaving() {
		this.save = false;
		return this;
	}

	public RegistryBuilder<T> disableSync() {
		this.sync = false;
		return this;
	}

	public RegistryBuilder<T> hasTags() {
		return this;
	}

	public RegistryBuilder<T> onCreate(BiFunction<IForgeRegistry<T>, RegistryBuilder<T>, ?> factory) {
		this.onCreate = factory;
		return this;
	}

	/** Called by {@link NewRegistryEvent}; not part of Forge's public API. */
	@SuppressWarnings("unchecked")
	SimpleForgeRegistry<T> build() {
		if (name == null)
			throw new IllegalStateException("Registry has no name");
		ResourceKey<Registry<T>> registryKey = key != null ? key : (ResourceKey<Registry<T>>) (ResourceKey<?>) ResourceKey.createRegistryKey(name);
		Registry<T> registry = new net.minecraft.core.MappedRegistry<>(registryKey, com.mojang.serialization.Lifecycle.stable());
		SimpleForgeRegistry<T> wrapper = RegistryManager.registerOwn(registryKey, registry);
		if (onCreate != null) onCreate.apply(wrapper, this);
		return wrapper;
	}

	public ResourceLocation getName() {
		return name;
	}

	public boolean isSaving() {
		return save;
	}

	public boolean isSynced() {
		return sync;
	}

	/** Present so code that asks whether the registry is vanilla compiles. */
	public boolean isVanilla() {
		return name != null && name.getNamespace().equals("minecraft") && BuiltInRegistries.REGISTRY.containsKey(name);
	}

}
