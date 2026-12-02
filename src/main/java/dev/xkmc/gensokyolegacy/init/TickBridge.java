package dev.xkmc.gensokyolegacy.init;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/**
 * Posts Forge's tick events from Fabric's server tick callbacks.
 *
 * <p>None of {@code ServerTickEvent}, {@code PlayerTickEvent} or {@code ClientTickEvent} were fired in
 * the port, so every tick-driven piece of the mod was dead: the schedulers (structure repair, delayed
 * tasks), the cooldown clock, the Hakkero menu's furnace half, pending-item delivery and the client
 * effect/render ticks. They are game events, so they go to the global bus.
 *
 * <p>The client half lives in the client entrypoint: this class must stay loadable on a dedicated
 * server.
 */
public final class TickBridge {

	private TickBridge() {
	}

	/** Dev counters, read by the -Dgl.p0test harness. */
	public static int serverTicks, playerTicks;

	public static void registerServer() {
		ServerTickEvents.START_SERVER_TICK.register(server -> {
			serverTicks++;
			MinecraftForge.EVENT_BUS.post(new TickEvent.ServerTickEvent(TickEvent.Phase.START, server));
			players(server, TickEvent.Phase.START);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			players(server, TickEvent.Phase.END);
			MinecraftForge.EVENT_BUS.post(new TickEvent.ServerTickEvent(TickEvent.Phase.END, server));
		});
	}

	private static void players(MinecraftServer server, TickEvent.Phase phase) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			playerTicks++;
			MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(phase, player));
		}
	}

}
