package dev.xkmc.l2library.init.events;

import dev.xkmc.l2library.capability.entity.GeneralCapabilityHolder;
import dev.xkmc.l2library.capability.player.PlayerCapabilityHolder;
import dev.xkmc.l2serial.serialization.codec.TagCodec;
import dev.xkmc.l2serial.util.Wrappers;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Fabric replacement for Forge's {@code BaseCapabilityEvents}: same four hooks, same order.
 *
 * <p>Forge fired these through the game event bus; Fabric exposes each one as a typed callback,
 * which removes the need for the annotation bus here.
 */
public final class CapabilityEvents {

	private CapabilityEvents() {
	}

	private static boolean initialized = false;

	public static void init() {
		if (initialized) return;
		initialized = true;

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.player));

		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) ->
				onClone(oldPlayer, newPlayer, !alive));

		EntityTrackingEvents.START_TRACKING.register((entity, tracker) -> {
			if (entity instanceof ServerPlayer target)
				onStartTracking(tracker, target);
		});

		ServerTickEvents.END_WORLD_TICK.register(level -> {
			for (Player player : level.players()) {
				if (!player.isAlive()) continue;
				for (PlayerCapabilityHolder<?> holder : PlayerCapabilityHolder.INTERNAL_MAP.values())
					holder.get(player).tick();
			}
		});
	}

	private static void onJoin(ServerPlayer player) {
		for (PlayerCapabilityHolder<?> holder : PlayerCapabilityHolder.INTERNAL_MAP.values()) {
			holder.network.toClientSyncAll(player);
			holder.network.toTracking(player);
		}
	}

	/** Mirrors Forge's {@code PlayerEvent.Clone}: copy the data, then let the holder react. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void onClone(ServerPlayer original, ServerPlayer replacement, boolean wasDeath) {
		for (PlayerCapabilityHolder<?> holder : PlayerCapabilityHolder.INTERNAL_MAP.values()) {
			CompoundTag tag = TagCodec.toTag(new CompoundTag(), holder.get(original));
			if (tag != null) {
				Wrappers.run(() -> TagCodec.fromTag(tag, holder.holder_class, holder.get(replacement), f -> true));
			}
			holder.get(replacement).onClone(wasDeath);
			holder.network.toClientSyncClone(replacement);
			holder.network.toTracking(replacement);
		}
	}

	private static void onStartTracking(ServerPlayer tracker, ServerPlayer target) {
		for (PlayerCapabilityHolder<?> holder : PlayerCapabilityHolder.INTERNAL_MAP.values())
			holder.network.startTracking(tracker, target);
	}

}
