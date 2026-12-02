package net.minecraftforge.event.server;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.eventbus.api.Event;

/** Fired after the dedicated/integrated server has stopped. */
public class ServerStoppedEvent extends Event {

	private final MinecraftServer server;

	public ServerStoppedEvent(MinecraftServer server) {
		this.server = server;
	}

	public MinecraftServer getServer() {
		return server;
	}

}
