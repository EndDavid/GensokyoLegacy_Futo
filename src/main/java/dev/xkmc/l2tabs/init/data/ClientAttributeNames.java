package dev.xkmc.l2tabs.init.data;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Forge let a modifier carry a {@code nameGetter} so the server could name a modifier and the client
 * would show that name. Vanilla's {@link AttributeModifier} has no such field, so the names the mod
 * receives over the network live here, keyed by modifier id; tooltips read them through {@link #name}.
 */
public final class ClientAttributeNames {

	private static final Map<UUID, Supplier<String>> NAMES = new LinkedHashMap<>();

	private ClientAttributeNames() {
	}

	public static void put(UUID id, Supplier<String> name) {
		NAMES.put(id, name);
	}

	public static String name(AttributeModifier modifier) {
		Supplier<String> supplier = NAMES.get(modifier.getId());
		return supplier == null ? modifier.getName() : supplier.get();
	}

	public static void clear() {
		NAMES.clear();
	}

}
