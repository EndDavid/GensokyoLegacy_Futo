package net.minecraftforge.registries;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.Event;

import java.util.ArrayList;
import java.util.List;

/**
 * Forge's hook for registering datapack (dynamic) registries.
 *
 * <p>Porting Lib owns the actual {@code RegistryDataLoader} mixin
 * ({@code RegistryEvents.NEW_DATAPACK_REGISTRY}); this class only records the request so
 * the bridge can forward it once that layer is wired (P7). Keeping the call shape means
 * the 147 dialog/quest/trade JSONs need no code change.
 */
public class DataPackRegistryEvent extends Event {

	/** Pending registrations, drained by the Porting Lib bridge. */
	public static final List<Request<?>> PENDING = new ArrayList<>();

	public static final class NewRegistry extends DataPackRegistryEvent {

		public <T> void dataPackRegistry(ResourceKey<Registry<T>> key, Codec<T> codec) {
			dataPackRegistry(key, codec, null);
		}

		public <T> void dataPackRegistry(ResourceKey<Registry<T>> key, Codec<T> codec, Codec<T> networkCodec) {
			PENDING.add(new Request<>(key, codec, networkCodec));
			// dev diagnostics: which side registered which datapack registry, and whether it is synced
			org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").debug(
					"datapack registry {} ({})", key.location(), networkCodec == null ? "local" : "synced");
			// Fabric's equivalent of Forge's event: hand the registry to RegistryDataLoader so the
			// JSON under data/<namespace>/<path>/ is loaded. Without this the dynamic registries
			// (dialog / dialog_starter / quest / trade) never exist and every lookup is empty.
			try {
				if (networkCodec != null) {
					net.fabricmc.fabric.api.event.registry.DynamicRegistries
							.registerSynced(key, codec, networkCodec);
				} else {
					net.fabricmc.fabric.api.event.registry.DynamicRegistries.register(key, codec);
				}
			} catch (Throwable t) {
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
						.warn("Could not register datapack registry {}", key.location(), t);
			}
		}

	}

	public record Request<T>(ResourceKey<Registry<T>> key, Codec<T> codec, Codec<T> networkCodec) {
	}

}
