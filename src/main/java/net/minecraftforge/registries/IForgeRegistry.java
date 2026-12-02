package net.minecraftforge.registries;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Set;

/**
 * Forge's registry view. Only the read side is ported: upstream code uses it to look
 * registries up ({@code getKey} / {@code getValue} / {@code containsKey}), never to
 * register through it — registration goes through {@link DeferredRegister} or
 * Registrate, both of which we own.
 */
public interface IForgeRegistry<T> extends Iterable<T> {

	ResourceLocation getKey(T value);

	T getValue(ResourceLocation key);

	boolean containsKey(ResourceLocation key);

	Collection<T> getValues();

	Set<ResourceLocation> getKeys();

	ResourceLocation getRegistryName();

	/** Codec for entries of this registry, encoded by id (Forge exposed the same thing). */
	com.mojang.serialization.Codec<T> getCodec();

	/** Holder view of an entry (Forge exposed this for attribute/tag lookups). */
	java.util.Optional<net.minecraft.core.Holder.Reference<T>> getHolder(T value);

	/** All registered values (Forge's name for the value set). */
	java.util.Set<T> getEntries();

	/** The registry's key, as used by datapack / codec APIs. */
	net.minecraft.resources.ResourceKey<net.minecraft.core.Registry<T>> getRegistryKey();

	/** Numeric ids exist in vanilla; kept for signature compatibility with Forge code. */
	int getID(T value);

	T getValue(int id);

}
