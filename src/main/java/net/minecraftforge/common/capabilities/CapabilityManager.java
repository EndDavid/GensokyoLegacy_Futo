package net.minecraftforge.common.capabilities;

import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hands out the singleton {@link Capability} for a declared token.
 *
 * <p>The token is always an anonymous subclass declared on the attachment class
 * ({@code public static final Capability<T> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {})}),
 * so the token class name identifies the capability uniquely and stably.
 */
public final class CapabilityManager {

	private static final Map<String, Capability<?>> REGISTRY = new ConcurrentHashMap<>();

	private CapabilityManager() {
	}

	@SuppressWarnings("unchecked")
	public static <T> Capability<T> get(CapabilityToken<T> token) {
		String key = token.getClass().getName();
		return (Capability<T>) REGISTRY.computeIfAbsent(key, name -> new Capability<>(toId(name)));
	}

	/** {@code a.b.C$1} / {@code a.b.C$2} -> {@code a_b/c/1}: readable and unique. */
	private static ResourceLocation toId(String className) {
		String path = className.replace('$', '/').replace('.', '_').toLowerCase();
		int slash = path.lastIndexOf('/');
		if (slash > 0) {
			String owner = path.substring(0, slash);
			String tail = path.substring(slash + 1);
			return new ResourceLocation("forge", owner + "/" + tail);
		}
		return new ResourceLocation("forge", path);
	}

	/** Same id used by {@link Capability#getName()}; exposed for debugging output. */
	public static Capability<?> byName(ResourceLocation name) {
		for (Capability<?> cap : REGISTRY.values()) {
			if (cap.getName().equals(name)) return cap;
		}
		return null;
	}

}
