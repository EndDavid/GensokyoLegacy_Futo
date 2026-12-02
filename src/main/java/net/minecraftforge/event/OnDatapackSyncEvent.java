package net.minecraftforge.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Fired when datapack contents are synced to a client (a player joins, or {@code /reload} runs).
 * {@code getPlayer()} is null for the "everyone" form, matching Forge.
 */
public class OnDatapackSyncEvent extends Event {

	private final List<ServerPlayer> players;
	private final ServerPlayer player;

	public OnDatapackSyncEvent(List<ServerPlayer> players, @Nullable ServerPlayer player) {
		this.players = players;
		this.player = player;
	}

	/** All players that should receive the sync. */
	public List<ServerPlayer> getPlayers() {
		return players;
	}

	/** The single player being synced, or null when the whole server is. */
	@Nullable
	public ServerPlayer getPlayer() {
		return player;
	}

}
