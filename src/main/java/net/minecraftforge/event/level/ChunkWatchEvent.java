package net.minecraftforge.event.level;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.eventbus.api.Event;

/** Fired when a chunk enters or leaves a player's view (tracking). */
public class ChunkWatchEvent extends Event {

	private final ServerPlayer player;
	private final ChunkPos pos;

	public ChunkWatchEvent(ServerPlayer player, ChunkPos pos) {
		this.player = player;
		this.pos = pos;
	}

	/** The level the chunk belongs to (Forge exposed it on the event). */
	public net.minecraft.server.level.ServerLevel getLevel() {
		return player.serverLevel();
	}

	public ServerPlayer getPlayer() {
		return player;
	}

	public ChunkPos getPos() {
		return pos;
	}

	public static class Watch extends ChunkWatchEvent {

		public Watch(ServerPlayer player, ChunkPos pos) {
			super(player, pos);
		}

	}

	public static class UnWatch extends ChunkWatchEvent {

		public UnWatch(ServerPlayer player, ChunkPos pos) {
			super(player, pos);
		}

	}

}
