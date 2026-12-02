package net.minecraftforge.common.capabilities;

import net.minecraftforge.eventbus.api.Event;

/**
 * Forge fires this so mods can declare block-entity / item capabilities up front.
 *
 * <p>This port resolves data capabilities through {@link CapabilityStore} (attach-on-first-use),
 * so the event is not needed for them. Item and block-entity capabilities are declared statically
 * instead; the class exists so registration code compiles and the listener has somewhere to live.
 */
public class RegisterCapabilitiesEvent extends Event {

	/** Forge's hook for declaring a capability type; the port registers lazily instead. */
	public <T> void register(Class<T> type) {
	}

}
