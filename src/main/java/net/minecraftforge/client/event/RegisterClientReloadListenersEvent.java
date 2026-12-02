package net.minecraftforge.client.event;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/** Fired during client setup so mods can add resource reload listeners. */
public class RegisterClientReloadListenersEvent extends Event implements IModBusEvent {

	public void registerReloadListener(PreparableReloadListener listener) {
		ClientRegistration.RELOAD_LISTENERS.add(listener);
	}

}
