package net.minecraftforge.event;

import net.minecraftforge.eventbus.api.Event;

/**
 * Forge's tick events. Fabric has separate client/server tick callbacks, so nothing dispatches
 * these yet; the classes exist so handlers written against Forge compile, and a bridge can post
 * them from {@code ServerTickEvents} when the mod's tick loop is wired up.
 */
public class TickEvent extends Event {

	public enum Phase {
		START,
		END
	}

	public final Phase phase;
	public final Object side;

	protected TickEvent(Phase phase, Object side) {
		this.phase = phase;
		this.side = side;
	}

	public static class PlayerTickEvent extends TickEvent {

		public final net.minecraft.world.entity.player.Player player;

		public PlayerTickEvent(Phase phase, net.minecraft.world.entity.player.Player player) {
			super(phase, player.level().isClientSide ? "CLIENT" : "SERVER");
			this.player = player;
		}

	}

	public static class LevelTickEvent extends TickEvent {

		public final net.minecraft.world.level.Level level;

		public LevelTickEvent(Phase phase, net.minecraft.world.level.Level level) {
			super(phase, level.isClientSide ? "CLIENT" : "SERVER");
			this.level = level;
		}

	}

	public static class ServerTickEvent extends TickEvent {

		private final net.minecraft.server.MinecraftServer server;

		public net.minecraft.server.MinecraftServer getServer() {
			return server;
		}


		public ServerTickEvent(Phase phase) {
			this(phase, net.minecraftforge.server.ServerHolder.get());
		}

		public ServerTickEvent(Phase phase, net.minecraft.server.MinecraftServer server) {
			super(phase, "SERVER");
			this.server = server;
		}

	}

	public static class ClientTickEvent extends TickEvent {

		public ClientTickEvent(Phase phase) {
			super(phase, "CLIENT");
		}

	}

}
