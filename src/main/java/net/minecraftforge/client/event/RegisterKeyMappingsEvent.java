package net.minecraftforge.client.event;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/** Fired during client setup so mods can add key bindings. */
public class RegisterKeyMappingsEvent extends Event implements IModBusEvent {

	public void register(KeyMapping mapping) {
		ClientRegistration.KEYS.put(mapping, Boolean.TRUE);
	}

}
