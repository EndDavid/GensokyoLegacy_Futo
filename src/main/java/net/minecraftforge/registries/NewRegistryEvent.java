package net.minecraftforge.registries;

import net.minecraftforge.eventbus.api.Event;

/**
 * Fired before {@link RegisterEvent} so mods can create their own registries.
 */
public class NewRegistryEvent extends Event {

	/** Forge's subclass used by Registrate's {@code makeRegistry}. */
	public static class Create extends NewRegistryEvent {
	}

	public IForgeRegistry<?> create(RegistryBuilder<?> builder) {
		return builder.build();
	}

}
