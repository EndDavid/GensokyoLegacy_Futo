package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Forge's two-phase registration: entries are declared during mod construction and flushed when
 * the registry event runs.
 *
 * <p>Fabric allows writing into the built-in registries during mod init, so {@code register(bus)}
 * flushes immediately — the same timing as Forge's {@code RegisterEvent}, just without the event.
 * Mod-created registries resolve through {@link RegistryManager}.
 */
public class DeferredRegister<T> {

	private final ResourceKey<? extends Registry<T>> registryKey;
	private final String modid;
	private final List<Entry<T>> entries = new ArrayList<>();

	private record Entry<T>(ResourceLocation id, RegistryObject<T> object, Supplier<? extends T> supplier) {
	}

	private DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String modid) {
		this.registryKey = registryKey;
		this.modid = modid;
	}

	public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> registryKey, String modid) {
		return new DeferredRegister<>(registryKey, modid);
	}

	public static <T> DeferredRegister<T> create(IForgeRegistry<T> registry, String modid) {
		return new DeferredRegister<>(ResourceKey.createRegistryKey(registry.getRegistryName()), modid);
	}

	/** Every deferred register created so far; a later retry pass flushes the ones that were early. */
	private static final java.util.List<DeferredRegister<?>> ALL = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** Flushes every deferred register again; used once all mods have initialised. */
	public static void flushAll() {
		for (DeferredRegister<?> register : ALL) register.flush();
	}

	public RegistryObject<T> register(String name, Supplier<? extends T> supplier) {
		if (!ALL.contains(this)) ALL.add(this);
		ResourceLocation id = new ResourceLocation(modid, name);
		RegistryObject<T> object = RegistryObject.create(id, registryKey);
		entries.add(new Entry<>(id, object, supplier));
		return object;
	}

	/**
	 * Hooks the registry event, which is when Forge flushed these entries.
	 *
	 * <p>The old version flushed immediately: at that moment the deferred register had no entries
	 * yet, so everything added afterwards stayed out of the game while its {@code RegistryObject}
	 * still answered {@code isPresent()} — invisible until a datapack referenced the entry.
	 */
	public void register(IEventBus bus) {
		bus.addListener(RegisterEvent.class, this::onRegister);
	}

	private void onRegister(RegisterEvent event) {
		if (event.getRegistryKey().equals(registryKey)) flush();
	}

	public void flush() {
		for (Entry<T> entry : entries) {
			if (entry.object().isPresent()) continue;
			T value = entry.supplier().get();
			if (value == null)
				throw new IllegalStateException("Registry entry " + entry.id() + " produced null");
			Registry<T> registry = registry();
			if (registry != null) {
				try {
					Registry.register(registry, entry.id(), value);
				} catch (Throwable t) {
					org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
							.error("could not register {} into {}", entry.id(), registryKey.location(), t);
				}
			}
			entry.object().updateReference(value);
		}
	}

	/**
	 * The vanilla registry backing this key.
	 *
	 * <p>Forge looked entries up through its own registry manager. Only registries this port wrapped
	 * live there, so built-in ones (features, placement modifiers, ...) used to resolve to null and
	 * the entry was skipped *silently* while still being marked present — the entries existed as
	 * objects but never reached the game. Fall back to the vanilla registry and say so loudly when
	 * neither knows the key.
	 */
	@SuppressWarnings("unchecked")
	private Registry<T> registry() {
		// The vanilla registry wins: a shim wrapper for the same key can be a different instance, and
		// writing into that one leaves the real registry (and therefore the game) without the entry.
		Registry<?> vanilla = net.minecraft.core.registries.BuiltInRegistries.REGISTRY
				.get(registryKey.location());
		if (vanilla != null) return (Registry<T>) vanilla;
		IForgeRegistry<T> forge = RegistryManager.ACTIVE.getRegistry(registryKey);
		if (forge instanceof SimpleForgeRegistry<T> simple) {
			Registry<T> unwrapped = simple.unwrap();
			if (unwrapped != null) return unwrapped;
		}
		org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
				.warn("No registry for {}: {} entries will be skipped", registryKey.location(), modid);
		return null;
	}

	public List<RegistryObject<T>> getEntries() {
		List<RegistryObject<T>> out = new ArrayList<>();
		for (Entry<T> entry : entries) out.add(entry.object());
		return out;
	}

	public ResourceKey<? extends Registry<T>> getRegistryKey() {
		return registryKey;
	}

	public String getNamespace() {
		return modid;
	}

}
