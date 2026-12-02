package dev.xkmc.gensokyolegacy.client;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Runs Forge's {@code Item#initializeClient} hook for every registered item.
 *
 * <p>On Forge the patch added that method to {@code Item} and the client called it once per item at
 * startup; the port's items still declare it (hats supply their head model through it), but nothing
 * invoked it, so {@link IClientItemExtensions#of} always returned the empty default — hats rendered
 * nothing on a mob's head and items that declare a custom renderer drew nothing in the GUI.
 *
 * <p>The hook is looked up reflectively because vanilla {@code Item} has no such method to override.
 */
public final class ClientExtensions {

	private static final Logger LOGGER = LogManager.getLogger("gensokyolegacy");

	private ClientExtensions() {
	}

	public static void registerAll() {
		int registered = 0;
		for (Item item : BuiltInRegistries.ITEM) {
			try {
				Method method = findInitializeClient(item.getClass());
				if (method == null) continue;
				method.setAccessible(true);
				Consumer<IClientItemExtensions> consumer = extensions ->
						IClientItemExtensions.register(item, extensions);
				method.invoke(item, consumer);
				registered++;
			} catch (Throwable t) {
				LOGGER.warn("Could not initialise client extensions for {}", item, t);
			}
		}
		List<String> ids = new ArrayList<>();
		for (Item item : IClientItemExtensions.REGISTRY.keySet())
			ids.add(BuiltInRegistries.ITEM.getKey(item).toString());
		java.util.Collections.sort(ids);
		LOGGER.info("Initialised client extensions for {} items: {}", registered, ids);
	}

	private static Method findInitializeClient(Class<?> cls) {
		for (Class<?> c = cls; c != null && c != Item.class; c = c.getSuperclass()) {
			for (Method method : c.getDeclaredMethods()) {
				if (!method.getName().equals("initializeClient")) continue;
				if (method.getParameterCount() != 1) continue;
				if (!method.getParameterTypes()[0].isAssignableFrom(Consumer.class)
						&& !Consumer.class.isAssignableFrom(method.getParameterTypes()[0])) continue;
				return method;
			}
		}
		return null;
	}

	/** Kept so the bridge has a single entry point for any future per-item client hooks. */
	public static BlockEntityWithoutLevelRenderer rendererOf(Item item) {
		return IClientItemExtensions.REGISTRY.containsKey(item)
				? IClientItemExtensions.REGISTRY.get(item).getCustomRenderer()
				: null;
	}

}
