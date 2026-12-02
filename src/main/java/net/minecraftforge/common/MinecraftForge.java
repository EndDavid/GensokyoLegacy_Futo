package net.minecraftforge.common;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.impl.SimpleEventBus;

/**
 * Forge's cross-mod event bus. Kept as a single instance because modules register listeners on
 * it at class-init; the dispatch implementation is the same reflective bus the mod bus uses.
 */
public final class MinecraftForge {

	public static final IEventBus EVENT_BUS = new SimpleEventBus("forge-bus");

	private MinecraftForge() {
	}

}
