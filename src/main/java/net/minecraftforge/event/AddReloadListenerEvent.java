package net.minecraftforge.event;

import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraftforge.eventbus.api.Event;

/** Fired on the server so mods can add datapack reload listeners. */
public class AddReloadListenerEvent extends Event {

	private final java.util.List<PreparableReloadListener> listeners = new java.util.ArrayList<>();

	public void addListener(PreparableReloadListener listener) {
		listeners.add(listener);
	}

	public java.util.List<PreparableReloadListener> getListeners() {
		return listeners;
	}

}
