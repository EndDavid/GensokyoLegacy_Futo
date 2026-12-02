package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Fired once per registry so entries can be created in that registry. Mirrors Forge: the
 * listener sees every registry's event and filters on {@link #getRegistryKey()}.
 */
public class RegisterEvent extends Event {

	private final ResourceKey<? extends Registry<?>> registryKey;
	private final Registry<?> registry;

	public RegisterEvent(ResourceKey<? extends Registry<?>> registryKey, Registry<?> registry) {
		this.registryKey = registryKey;
		this.registry = registry;
	}

	public ResourceKey<? extends Registry<?>> getRegistryKey() {
		return registryKey;
	}

	/** Every registry a mod could register into: the built-ins plus mod-created ones. */
	/**
	 * Registries in the order they must be filled.
	 *
	 * <p>Forge relied on vanilla's registry creation order; a mod effect or item constructor may read
	 * entries from a registry that has to be complete first (attributes are the common case), so the
	 * order is spelled out instead of inherited from a map.
	 */
	private static final List<ResourceKey<? extends Registry<?>>> ORDER = List.of(
			net.minecraft.core.registries.Registries.ATTRIBUTE,
			net.minecraft.core.registries.Registries.MOB_EFFECT,
			net.minecraft.core.registries.Registries.ENCHANTMENT,
			net.minecraft.core.registries.Registries.POTION,
			net.minecraft.core.registries.Registries.PARTICLE_TYPE,
			net.minecraft.core.registries.Registries.BLOCK,
			net.minecraft.core.registries.Registries.ITEM,
			net.minecraft.core.registries.Registries.ENTITY_TYPE,
			net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE,
			net.minecraft.core.registries.Registries.MENU,
			net.minecraft.core.registries.Registries.RECIPE_TYPE,
			net.minecraft.core.registries.Registries.RECIPE_SERIALIZER,
			net.minecraft.core.registries.Registries.SOUND_EVENT,
			net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB,
			net.minecraft.core.registries.Registries.LOOT_CONDITION_TYPE,
			net.minecraft.core.registries.Registries.STRUCTURE_TYPE,
			net.minecraft.core.registries.Registries.STRUCTURE_PIECE,
			net.minecraft.core.registries.Registries.FEATURE,
			net.minecraft.core.registries.Registries.BIOME_SOURCE,
			net.minecraft.core.registries.Registries.CHUNK_GENERATOR,
			net.minecraft.core.registries.Registries.PLACEMENT_MODIFIER_TYPE,
			net.minecraft.core.registries.Registries.TRUNK_PLACER_TYPE,
			net.minecraft.core.registries.Registries.FOLIAGE_PLACER_TYPE,
			net.minecraft.core.registries.Registries.CARVER);

	public static List<RegisterEvent> all() {
		List<RegisterEvent> events = new ArrayList<>();
		Map<ResourceKey<? extends Registry<?>>, Registry<?>> remaining = new java.util.LinkedHashMap<>();
		for (var entry : BuiltInRegistries.REGISTRY.entrySet()) {
			remaining.put(entry.getKey(), entry.getValue());
		}
		for (var key : ORDER) {
			Registry<?> registry = remaining.remove(key);
			if (registry != null) events.add(new RegisterEvent(key, registry));
		}
		for (var entry : remaining.entrySet()) {
			events.add(new RegisterEvent(entry.getKey(), entry.getValue()));
		}
		for (var own : RegistryManager.ownRegistries()) {
			events.add(new RegisterEvent(own.key(), own.registry()));
		}
		return events;
	}

	@SuppressWarnings("unchecked")
	public <T> void register(ResourceKey<? extends Registry<T>> key, Consumer<Registry<T>> action) {
		if (!key.location().equals(registryKey.location())) return;
		action.accept((Registry<T>) registry);
	}

	@SuppressWarnings("unchecked")
	public <T> void register(ResourceKey<? extends Registry<T>> key, ResourceLocation id, Supplier<T> supplier) {
		if (!key.location().equals(registryKey.location())) return;
		Registry.register((Registry<T>) registry, id, supplier.get());
	}

}
