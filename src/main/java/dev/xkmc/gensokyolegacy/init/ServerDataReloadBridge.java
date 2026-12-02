package dev.xkmc.gensokyolegacy.init;

import dev.xkmc.l2library.serial.config.PacketHandlerWithConfig;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Registers the mod's config/datamap reload listeners with Fabric.
 *
 * <p>Forge fired {@code AddReloadListenerEvent} while reloading server data, and l2library hooked its
 * per-config listeners there. Nothing posted that event in the port, so the merged configs stayed
 * empty — which is why data maps looked broken: a bed had no character data
 * ({@code BedData.of(...) == null}), so it never linked to its structure and the structure never
 * scheduled its visitor.
 */
public final class ServerDataReloadBridge {

	private ServerDataReloadBridge() {
	}

	public static void register() {
		int count = 0;
		for (var entry : PacketHandlerWithConfig.fabricReloadListeners().entrySet()) {
			ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(
					new Wrapped(entry.getValue(), entry.getKey()));
			count++;
		}
		org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
				.info("Registered {} server data reload listeners", count);
	}

	private record Wrapped(PreparableReloadListener delegate, ResourceLocation id)
			implements IdentifiableResourceReloadListener, PreparableReloadListener {

		@Override
		public ResourceLocation getFabricId() {
			return id;
		}

		@Override
		public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager,
											  ProfilerFiller preparationsProfiler,
											  ProfilerFiller reloadProfiler, Executor backgroundExecutor,
											  Executor gameExecutor) {
			return delegate.reload(barrier, manager, preparationsProfiler, reloadProfiler,
					backgroundExecutor, gameExecutor);
		}

	}

}
