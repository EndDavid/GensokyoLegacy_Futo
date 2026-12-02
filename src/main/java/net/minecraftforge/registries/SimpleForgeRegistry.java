package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Iterator;
import java.util.Set;

/**
 * {@link IForgeRegistry} backed by a vanilla {@link Registry}. Forge kept a parallel
 * registry with numeric ids and sync bookkeeping; vanilla's {@link Registry} already
 * provides both, so this is a thin adapter.
 */
public final class SimpleForgeRegistry<T> implements IForgeRegistry<T> {

	private final Registry<T> registry;

	public SimpleForgeRegistry(Registry<T> registry) {
		this.registry = registry;
	}

	@Override
	public ResourceLocation getKey(T value) {
		return registry.getKey(value);
	}

	@Override
	public T getValue(ResourceLocation key) {
		return registry.get(key);
	}

	@Override
	public boolean containsKey(ResourceLocation key) {
		return registry.containsKey(key);
	}

	@Override
	public Collection<T> getValues() {
		return registry.stream().toList();
	}

	@Override
	public Set<ResourceLocation> getKeys() {
		return registry.keySet();
	}

	@Override
	public ResourceLocation getRegistryName() {
		return registry.key().location();
	}

	@Override
	@SuppressWarnings("unchecked")
	public net.minecraft.resources.ResourceKey<Registry<T>> getRegistryKey() {
		return (net.minecraft.resources.ResourceKey<Registry<T>>) (Object) registry.key();
	}

	@Override
	public java.util.Set<T> getEntries() {
		java.util.Set<T> out = new java.util.LinkedHashSet<>();
		for (T value : registry) out.add(value);
		return out;
	}

	@Override
	public java.util.Optional<net.minecraft.core.Holder.Reference<T>> getHolder(T value) {
		return registry.getResourceKey(value).flatMap(registry::getHolder);
	}

	@Override
	public com.mojang.serialization.Codec<T> getCodec() {
		return registry.byNameCodec();
	}

	@Override
	public int getID(T value) {
		return registry.getId(value);
	}

	@Override
	public T getValue(int id) {
		return registry.byId(id);
	}

	/** The vanilla registry this view wraps. */
	public Registry<T> unwrap() {
		return registry;
	}

	@Override
	public Iterator<T> iterator() {
		return registry.iterator();
	}

}
