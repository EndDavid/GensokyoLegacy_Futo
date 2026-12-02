package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Event;

/** Player-scoped events; Forge fired these from the game bus, the port bridges them per hook. */
public class PlayerEvent extends Event {

	public final Player player;

	public PlayerEvent(Player player) {
		this.player = player;
	}

	public Player getEntity() {
		return player;
	}

	public static class PlayerLoggedInEvent extends PlayerEvent {

		public PlayerLoggedInEvent(Player player) {
			super(player);
		}

	}

	public static class PlayerLoggedOutEvent extends PlayerEvent {

		public PlayerLoggedOutEvent(Player player) {
			super(player);
		}

	}

	/** Fired when a player respawns; {@code original} is the entity that died. */
	public static class Clone extends PlayerEvent {

		private final Player original;
		private final boolean wasDeath;

		public Clone(Player original, Player replacement, boolean wasDeath) {
			super(replacement);
			this.original = original;
			this.wasDeath = wasDeath;
		}

		public Player getOriginal() {
			return original;
		}

		public boolean isWasDeath() {
			return wasDeath;
		}

	}

	public static class PlayerRespawnEvent extends PlayerEvent {

		private final Player oldPlayer;

		public PlayerRespawnEvent(Player oldPlayer, Player newPlayer) {
			super(newPlayer);
			this.oldPlayer = oldPlayer;
		}

		public Player getOldPlayer() {
			return oldPlayer;
		}

	}

	public static class StopTracking extends PlayerEvent {

		private final net.minecraft.world.entity.Entity entity;

		public StopTracking(Player player, net.minecraft.world.entity.Entity entity) {
			super(player);
			this.entity = entity;
		}

		/** The entity that stopped being tracked (the player is {@link #getEntity()}). */
		public net.minecraft.world.entity.Entity getTrackedEntity() {
			return entity;
		}

	}

	public static class StartTracking extends PlayerEvent {

		private final net.minecraft.world.entity.Entity target;

		public StartTracking(Player player, net.minecraft.world.entity.Entity target) {
			super(player);
			this.target = target;
		}

		public net.minecraft.world.entity.Entity getTarget() {
			return target;
		}

		public net.minecraft.world.entity.Entity getTrackedEntity() {
			return target;
		}

	}

}
