package dev.xkmc.gensokyolegacy.init;

import net.minecraftforge.event.TickEvent;

/**
 * Posts Forge's {@link TickEvent.LevelTickEvent} on both sides.
 *
 * <p>Nothing posted it in the port, so every listener was dead — notably the danmaku render
 * helper, which advances the client-side projectile cache from this event. Without it flying
 * bullets have a renderer but are drawn from an empty queue, i.e. they are invisible.
 */
public final class LevelTickBridge {

	private LevelTickBridge() {
	}

	public static void post(net.minecraft.world.level.Level level, boolean start) {
		if (level == null) return;
		// Not an IModBusEvent: registerAnnotated puts these handlers on the global bus, so that is
		// where the event has to be posted. Posting only to the mod bus silently reached nobody.
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
				new TickEvent.LevelTickEvent(start ? TickEvent.Phase.START : TickEvent.Phase.END, level));
	}

	public static void registerServer() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.START_WORLD_TICK
				.register(level -> post(level, true));
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_WORLD_TICK
				.register(level -> post(level, false));
	}

}
