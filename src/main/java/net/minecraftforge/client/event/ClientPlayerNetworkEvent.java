package net.minecraftforge.client.event;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.eventbus.api.Event;

/**
 * Connection lifecycle events on the client. Fabric exposes the same moments through
 * {@code ClientPlayConnectionEvents}; the bridge posts these so client state can be reset.
 */
public class ClientPlayerNetworkEvent extends Event {

	protected final ClientPacketListener connection;
	protected final LocalPlayer player;

	protected ClientPlayerNetworkEvent(ClientPacketListener connection, LocalPlayer player) {
		this.connection = connection;
		this.player = player;
	}

	public ClientPacketListener getConnection() {
		return connection;
	}

	public LocalPlayer getPlayer() {
		return player;
	}

	/** Forge's alias: for a login/clone event the player *is* the new one. */
	public LocalPlayer getNewPlayer() {
		return player;
	}

	public static class LoggingIn extends ClientPlayerNetworkEvent {

		public LoggingIn(ClientPacketListener connection, LocalPlayer player) {
			super(connection, player);
		}

	}

	public static class LoggingOut extends ClientPlayerNetworkEvent {

		public LoggingOut(ClientPacketListener connection, LocalPlayer player) {
			super(connection, player);
		}

	}

	/** Fired when the client player is replaced (respawn / dimension change). */
	public static class Clone extends ClientPlayerNetworkEvent {

		private final LocalPlayer oldPlayer;

		public Clone(ClientPacketListener connection, LocalPlayer oldPlayer, LocalPlayer newPlayer) {
			super(connection, newPlayer);
			this.oldPlayer = oldPlayer;
		}

		public LocalPlayer getOldPlayer() {
			return oldPlayer;
		}

	}

}
