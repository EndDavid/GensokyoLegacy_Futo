package net.minecraftforge.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.eventbus.api.Event;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Forge fires this when an object's capabilities are first requested; modules arm it by calling
 * {@link #addCapability}. The object is a {@code Player}, {@code LevelChunk}, {@code Level}, etc.
 */
public class AttachCapabilitiesEvent<T> extends Event {

	private final T object;
	private final Map<ResourceLocation, ICapabilityProvider> providers = new LinkedHashMap<>();

	public AttachCapabilitiesEvent(T object) {
		this.object = object;
	}

	public T getObject() {
		return object;
	}

	public void addCapability(ResourceLocation key, ICapabilityProvider provider) {
		providers.put(key, provider);
	}

	public Map<ResourceLocation, ICapabilityProvider> getCapabilities() {
		return providers;
	}

}
