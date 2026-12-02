package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Forge's lazy registry handle: an id plus a value that may only be filled once the
 * registry event runs.
 *
 * <p>Fabric registers eagerly, so the value is normally available immediately; the lazy
 * {@link #get()} path exists for entries created before their registry is populated and
 * falls back to a live lookup.
 */
public class RegistryObject<T> implements Supplier<T> {

	private final ResourceLocation id;
	private final ResourceKey<? extends Registry<T>> registryKey;
	private T value;

	private RegistryObject(ResourceLocation id, ResourceKey<? extends Registry<T>> registryKey, T value) {
		this.id = id;
		this.registryKey = registryKey;
		this.value = value;
	}

	public static <T> RegistryObject<T> create(ResourceLocation id, ResourceLocation registryName, String modid) {
		return new RegistryObject<>(id, ResourceKey.createRegistryKey(registryName), null);
	}

	public static <T> RegistryObject<T> create(ResourceLocation id, ResourceKey<? extends Registry<T>> registryKey) {
		return new RegistryObject<>(id, registryKey, null);
	}

	/** The "no value" handle. Registrate reflects on this name to build its EMPTY entry. */
	public static <T> RegistryObject<T> empty() {
		return new RegistryObject<>(new ResourceLocation("minecraft", "empty"), null, null);
	}

	public static <T> RegistryObject<T> of(ResourceLocation id, T value) {
		return new RegistryObject<>(id, null, value);
	}

	@Override
	public T get() {
		T present = value;
		if (present != null) return present;
		T resolved = lookup();
		if (resolved == null)
			throw new NullPointerException("Registry object not present: " + id);
		value = resolved;
		return resolved;
	}

	public T getUnchecked() {
		return value;
	}

	public boolean isPresent() {
		return value != null || lookup() != null;
	}

	public ResourceLocation getId() {
		return id;
	}

	@SuppressWarnings("unchecked")
	public ResourceKey<T> getKey() {
		return ResourceKey.create((ResourceKey<Registry<T>>) registryKey, id);
	}

	@SuppressWarnings("unchecked")
	public ResourceKey<? extends Registry<T>> getRegistryKey() {
		return registryKey;
	}

	public void updateReference(T value) {
		this.value = value;
	}

	/** Forge re-links entries when a registry event fires; vanilla needs nothing here. */
	@SuppressWarnings("unchecked")
	public void updateReference(IForgeRegistry<? super T> registry) {
		if (value == null && registry != null) {
			T found = (T) registry.getValue(id);
			if (found != null) value = found;
		}
	}

	/** Forge re-links entries when the registry event fires; here the lazy lookup suffices. */
	public void updateReference(RegisterEvent event) {
		if (value == null && registryKey != null
				&& event.getRegistryKey().location().equals(registryKey.location()))
			value = lookup();
	}

	public Stream<T> stream() {
		return isPresent() ? Stream.of(get()) : Stream.empty();
	}

	public void ifPresent(Consumer<? super T> consumer) {
		if (isPresent()) consumer.accept(get());
	}

	public <U> Optional<U> map(Function<? super T, ? extends U> mapper) {
		return isPresent() ? Optional.ofNullable(mapper.apply(get())) : Optional.empty();
	}

	public T orElse(T other) {
		return isPresent() ? get() : other;
	}

	public T orElseGet(Supplier<? extends T> other) {
		return isPresent() ? get() : other.get();
	}

	@SuppressWarnings("unchecked")
	private T lookup() {
		if (registryKey == null) return null;
		Registry<?> registry = registryFor(registryKey);
		if (registry == null) return null;
		// `Registry#get` answers the *default* entry for an unknown id on defaulted registries
		// (memory_module_type defaults to minecraft:dummy). Using it here made isPresent() true for
		// every memory/sensor entry, so the deferred register skipped them all and the game only ever
		// saw the default object.
		if (!registry.containsKey(id)) return null;
		return (T) registry.get(id);
	}


	/**
	 * Mod-created (Forge {@code makeRegistry}) registries are not in {@link BuiltInRegistries}; they
	 * live in {@link RegistryManager}. Looking only at the built-ins made every entry registered into
	 * such a registry look absent even though the registry itself was populated — which is what broke
	 * {@code PlayerSlot.ofInventory} and therefore every hakkero/talisman/doll menu.
	 */
	@SuppressWarnings({"unchecked", "rawtypes"})
	private static Registry<?> registryFor(ResourceKey<? extends Registry<?>> key) {
		Registry<?> registry = BuiltInRegistries.REGISTRY.get(key.location());
		if (registry != null) return registry;
		IForgeRegistry<?> own = RegistryManager.ACTIVE.getRegistry((ResourceKey) key);
		if (own instanceof SimpleForgeRegistry<?> simple) return simple.unwrap();
		return null;
	}

}
