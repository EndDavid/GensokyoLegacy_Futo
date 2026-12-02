package dev.xkmc.gensokyolegacy.init;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.ChunkWatchEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The level/chunk half of the P2 cluster: chunk load, per-player chunk watch, level unload and the
 * datapack sync that pushes server config to clients.
 *
 * <p>Fabric has no per-chunk watch event, so watch/unwatch is derived from each player's chunk
 * position moving: when the centre changes, the chunks that left the view window are unwatched and
 * the ones that entered are watched. That runs only when a player crosses a chunk border.
 */
public final class P2Bridges {

	/** Dev counters, read by the -Dgl.p2test harness. */
	public static int chunkLoad, watch, unwatch, datapackSync, levelUnload;

	private static final Map<UUID, ChunkPos> CENTERS = new HashMap<>();

	private P2Bridges() {
	}

	public static void registerServer() {
		// Forge's EntityAttributeModificationEvent counterpart: every living entity gets the
		// l2damagetracker attributes when it enters the world.
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register(
				(entity, world) -> {
					if (entity instanceof net.minecraft.world.entity.LivingEntity living)
						DamageAttributes.apply(living);
				});

		ServerChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
			chunkLoad++;
			MinecraftForge.EVENT_BUS.post(new ChunkEvent.Load(level, chunk));
		});

		ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
			if (player == null) return;
			datapackSync++;
			MinecraftForge.EVENT_BUS.post(new OnDatapackSyncEvent(List.of(player), player));
		});

		// Forge fired one unload per level; Fabric only tells us the server is stopping, so replay it
		// for every level it still holds (the party ticker / area effects only need the clear call).
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			if (server != null) dev.xkmc.gensokyolegacy.event.CommonEventBridges.postTagsUpdated(server.registryAccess());
		});

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			dev.xkmc.gensokyolegacy.event.CommonEventBridges.postTagsUpdated(server.registryAccess());
		});

		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			dev.xkmc.gensokyolegacy.event.CommonEventBridges.postServerStopped(server);
			for (var level : server.getAllLevels()) {
				levelUnload++;
				MinecraftForge.EVENT_BUS.post(new LevelEvent.Unload(level));
			}
			CENTERS.clear();
		});

		ServerTickEvents.END_SERVER_TICK.register(P2Bridges::tickWatch);
	}

	private static void tickWatch(MinecraftServer server) {
		int radius = server.getPlayerList().getViewDistance();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ChunkPos now = player.chunkPosition();
			ChunkPos before = CENTERS.put(player.getUUID(), now);
			if (now.equals(before)) continue;
			Set<Long> old = before == null ? Set.of() : around(before, radius);
			Set<Long> next = around(now, radius);
			for (long key : old) {
				if (next.contains(key)) continue;
				unwatch++;
				MinecraftForge.EVENT_BUS.post(new ChunkWatchEvent.UnWatch(player, new ChunkPos(key)));
			}
			for (long key : next) {
				if (old.contains(key)) continue;
				watch++;
				MinecraftForge.EVENT_BUS.post(new ChunkWatchEvent.Watch(player, new ChunkPos(key)));
			}
		}
	}

	private static Set<Long> around(ChunkPos center, int radius) {
		Set<Long> out = new HashSet<>((2 * radius + 1) * (2 * radius + 1));
		for (int dx = -radius; dx <= radius; dx++)
			for (int dz = -radius; dz <= radius; dz++)
				out.add(ChunkPos.asLong(center.x + dx, center.z + dz));
		return out;
	}

}
