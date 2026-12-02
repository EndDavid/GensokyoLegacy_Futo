package net.minecraftforge.common.capabilities;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.util.LazyOptional;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Per-object capability providers.
 *
 * <p>Forge patched {@code Entity#getCapability} into the vanilla class and fired
 * {@link AttachCapabilitiesEvent} lazily. Patching vanilla is avoidable here: the mod always
 * resolves capabilities through l2library's holders, so this store is the single lookup point.
 *
 * <p>Attachment happens on first access and is cached per object identity. Persistence is
 * deliberately not implemented yet: Forge wrote the serializers into the entity's
 * {@code ForgeCaps} tag, and reproducing that needs a save/load hook — tracked as the next step.
 */
public final class CapabilityStore {

	private static final Map<Object, Map<ResourceLocation, ICapabilityProvider>> ATTACHED =
			Collections.synchronizedMap(new WeakHashMap<>());

	/** Set by the mod bootstrap: builds an object's providers on first access. */
	private static java.util.function.Consumer<Object> attacher;

	private CapabilityStore() {
	}

	public static void setAttacher(java.util.function.Consumer<Object> attacher) {
		CapabilityStore.attacher = attacher;
	}

	/** Arms (or re-arms) an object's providers; the mod's attach listener runs here. */
	public static void attach(Object object, Map<ResourceLocation, ICapabilityProvider> providers) {
		ATTACHED.put(object, providers);
	}

	public static Map<ResourceLocation, ICapabilityProvider> providers(Object object) {
		Map<ResourceLocation, ICapabilityProvider> map = ATTACHED.get(object);
		return map == null ? Map.of() : map;
	}

	public static boolean isAttached(Object object) {
		return ATTACHED.containsKey(object);
	}

	public static <T> LazyOptional<T> get(Object object, Capability<T> capability, Direction side) {
		ensureAttached(object);
		for (ICapabilityProvider provider : providers(object).values()) {
			LazyOptional<T> optional = provider.getCapability(capability, side);
			if (optional != null && optional.isPresent()) return optional;
		}
		return LazyOptional.empty();
	}

	public static <T> LazyOptional<T> get(Object object, Capability<T> capability) {
		return get(object, capability, null);
	}

	/** Fires the mod's attach pass once per object. */
	public static void ensureAttached(Object object) {
		if (isAttached(object) || attacher == null) return;
		attacher.accept(object);
	}

	/** Drops an object's providers (entity removed); the weak map would do this eventually. */
	public static void invalidate(Object object) {
		ATTACHED.remove(object);
	}

}
