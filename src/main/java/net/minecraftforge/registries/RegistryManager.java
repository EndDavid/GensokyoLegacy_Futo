package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Forge's registry manager. Vanilla registries resolve through {@link BuiltInRegistries};
 * mod-created registries (Forge's {@code makeRegistry}) live in {@link #OWN}.
 *
 * <p>Forge could append to the registry list before it froze. Fabric cannot add a new
 * <em>built-in</em> registry after bootstrap, so mod-created registries are kept in this
 * side table and every lookup goes through the shim — which is enough because only mod
 * code ever asks for them.
 */
public final class RegistryManager {

	public static final RegistryManager ACTIVE = new RegistryManager();

	private static final Map<ResourceKey<? extends Registry<?>>, SimpleForgeRegistry<?>> OWN = new LinkedHashMap<>();

	private RegistryManager() {
	}

	@SuppressWarnings("unchecked")
	public <T> IForgeRegistry<T> getRegistry(ResourceKey<? extends Registry<T>> key) {
		SimpleForgeRegistry<?> own = OWN.get(key);
		if (own != null) return (SimpleForgeRegistry<T>) own;
		Registry<?> registry = BuiltInRegistries.REGISTRY.get(key.location());
		if (registry == null) return null;
		return new SimpleForgeRegistry<>((Registry<T>) registry);
	}

	/** Registers a mod-created registry so lookups can find it. */
	static <T> SimpleForgeRegistry<T> registerOwn(ResourceKey<Registry<T>> key, Registry<T> registry) {
		SimpleForgeRegistry<T> wrapper = new SimpleForgeRegistry<>(registry);
		OWN.put(key, wrapper);
		return wrapper;
	}

	public static boolean isOwn(ResourceKey<? extends Registry<?>> key) {
		return OWN.containsKey(key);
	}

	/** Snapshot of the mod-created registries, for {@code RegisterEvent.all()}. */
	static java.util.List<OwnEntry> ownRegistries() {
		java.util.List<OwnEntry> out = new java.util.ArrayList<>();
		for (var e : OWN.entrySet()) out.add(new OwnEntry(e.getKey(), ((SimpleForgeRegistry<?>) e.getValue()).unwrap()));
		return out;
	}

	record OwnEntry(ResourceKey<? extends Registry<?>> key, Registry<?> registry) {
	}

}
