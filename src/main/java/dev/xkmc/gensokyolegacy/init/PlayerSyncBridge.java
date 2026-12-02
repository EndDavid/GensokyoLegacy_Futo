package dev.xkmc.gensokyolegacy.init;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Posts Forge's player lifecycle events from Fabric's server hooks.
 *
 * <p>Nothing fired them in the port, so the dolls never restored on join or respawn, tracked
 * effects never started or stopped for a viewer, and the respawn copy step never ran.
 *
 * <p>Every callback is null-guarded: the player is already detached in some disconnect paths, and
 * the handlers dereference {@code getEntity()} on the assumption that a real player is attached.
 */
public final class PlayerSyncBridge {

	/** Dev counters, read by the -Dgl.p1test harness. */
	public static int login, logout, respawn, clone, startTracking, stopTracking;

	private PlayerSyncBridge() {
	}

	/**
	 * Reach attributes in the Fabric stack ({@code reach-entity-attributes}) are <b>bonuses</b> on
	 * top of vanilla's hard-coded reach: REA computes {@code vanillaBase + attributeValue}, so a
	 * base value of 0 means "vanilla reach".
	 *
	 * <p>An earlier port version copied Forge's defaults (4.5 block / 3.0 entity) into the base
	 * value. REA then added the vanilla base on top, which doubled the real reach: picking went from
	 * 6 to 10.5 blocks and the attack range from 3 to 6 blocks (the reported "attack range
	 * abnormally increased"). The attribute base must stay 0 and the Forge-looking numbers are
	 * display-only, provided as {@code intrinsic} in {@code data/l2tabs/.../vanilla.json}.
	 *
	 * <p>Saved games written by that earlier version still carry the inflated base values, so join
	 * and respawn migrate exactly those legacy defaults back to 0.
	 */
	private static void fixReachAttributes(net.minecraft.server.level.ServerPlayer player) {
		boolean changed = resetLegacyReach(player, net.minecraftforge.common.ForgeMod.BLOCK_REACH.value(), 4.5);
		changed |= resetLegacyReach(player, net.minecraftforge.common.ForgeMod.ENTITY_REACH.value(), 3.0);
		// The attribute packet is normally only sent on join; re-send so an existing world whose
		// player data still holds the old inflated base gets the corrected value on the client too
		// (otherwise the client keeps picking at the doubled reach while the server rejects it).
		if (changed && player.connection != null) {
			player.connection.send(new net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket(
					player.getId(), player.getAttributes().getSyncableAttributes()));
		}
	}

	private static boolean resetLegacyReach(net.minecraft.world.entity.LivingEntity entity,
											net.minecraft.world.entity.ai.attributes.Attribute attribute,
											double legacyBase) {
		var instance = entity.getAttribute(attribute);
		if (instance == null || instance.getBaseValue() != legacyBase) return false;
		instance.setBaseValue(0);
		return true;
	}

	public static void registerServer() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			var player = handler.getPlayer();
			if (player == null) return;
			login++;
			fixReachAttributes(player);
			MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(player));
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			var player = handler.getPlayer();
			if (player == null) return;
			logout++;
			if (System.getProperty("gl.p1test") != null) {
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
						"p1test server: PlayerLoggedOutEvent posted for {}", player.getGameProfile().getName());
			}
			MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(player));
		});

		// COPY_FROM runs while the new player is being built: this is Forge's PlayerEvent.Clone.
		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
			if (oldPlayer == null || newPlayer == null) return;
			clone++;
			MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(oldPlayer, newPlayer, !alive));
		});

		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (newPlayer == null) return;
			respawn++;
			fixReachAttributes(newPlayer);
			MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(
					oldPlayer == null ? newPlayer : oldPlayer, newPlayer));
		});

		EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
			if (entity == null || player == null) return;
			startTracking++;
			MinecraftForge.EVENT_BUS.post(new PlayerEvent.StartTracking(player, entity));
		});

		EntityTrackingEvents.STOP_TRACKING.register((entity, player) -> {
			if (entity == null || player == null) return;
			stopTracking++;
			MinecraftForge.EVENT_BUS.post(new PlayerEvent.StopTracking(player, entity));
		});
	}

}
