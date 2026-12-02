package net.minecraftforge.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Forge's packet-handling context. The Fabric dispatcher already runs packet
 * handlers on the main thread, so {@link #enqueueWork(Runnable)} executes inline
 * and {@link #setPacketHandled(boolean)} only records the flag.
 */
public final class NetworkEvent {

	private NetworkEvent() {
	}

	public static final class Context {

		private final NetworkDirection direction;
		private final Player sender;
		private boolean handled;

		public Context(NetworkDirection direction, Player sender) {
			this.direction = direction;
			this.sender = sender;
		}

		public NetworkDirection getDirection() {
			return direction;
		}

		/** The sending player, or null on the client side. */
		public ServerPlayer getSender() {
			return sender instanceof ServerPlayer player ? player : null;
		}

		public void enqueueWork(Runnable runnable) {
			runnable.run();
		}

		public void setPacketHandled(boolean handled) {
			this.handled = handled;
		}

		public boolean isPacketHandled() {
			return handled;
		}

	}

}
