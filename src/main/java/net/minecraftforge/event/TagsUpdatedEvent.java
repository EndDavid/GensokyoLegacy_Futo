package net.minecraftforge.event;

import net.minecraft.core.RegistryAccess;
import net.minecraftforge.eventbus.api.Event;

/** Posted after tags are reloaded; {@code SERVER_DATA_LOAD} is the one the mod cares about. */
public class TagsUpdatedEvent extends Event {

	public enum UpdateCause {
		SERVER_DATA_LOAD,
		CLIENT_DATA_LOAD
	}

	private final RegistryAccess registryAccess;
	private final boolean client;
	private final UpdateCause cause;

	public TagsUpdatedEvent(RegistryAccess registryAccess, boolean client, UpdateCause cause) {
		this.registryAccess = registryAccess;
		this.client = client;
		this.cause = cause;
	}

	public TagsUpdatedEvent(RegistryAccess registryAccess, boolean client) {
		this(registryAccess, client, client ? UpdateCause.CLIENT_DATA_LOAD : UpdateCause.SERVER_DATA_LOAD);
	}

	public RegistryAccess getRegistryAccess() {
		return registryAccess;
	}

	public boolean isClient() {
		return client;
	}

	public UpdateCause getUpdateCause() {
		return cause;
	}

}
