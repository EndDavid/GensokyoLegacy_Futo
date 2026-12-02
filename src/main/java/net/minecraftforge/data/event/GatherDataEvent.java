package net.minecraftforge.data.event;

import net.minecraft.data.DataGenerator;
import net.minecraft.core.HolderLookup;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import io.github.fabricators_of_create.porting_lib.data.ExistingFileHelper;

/**
 * Forge's datagen entry event.
 *
 * <p>This port has deliberately dropped datagen: the 2965 generated JSONs are committed
 * and shipped as-is. The event class is kept only so Registrate's provider layer — which
 * is part of the registration DSL and must still compile — has its type. It is never
 * fired, so no provider ever runs.
 */
public class GatherDataEvent extends Event implements IModBusEvent {

	private final DataGenerator generator;
	private final ExistingFileHelper existingFileHelper;

	public GatherDataEvent(DataGenerator generator, ExistingFileHelper existingFileHelper) {
		this.generator = generator;
		this.existingFileHelper = existingFileHelper;
	}

	public DataGenerator getGenerator() {
		return generator;
	}

	/** Registrate's provider wiring asks the event, so this must exist even though datagen is off. */
	public net.minecraft.data.PackOutput getPackOutput() {
		throw new UnsupportedOperationException(
				"Datagen is not part of this port: generated resources are shipped in the jar");
	}

	public ExistingFileHelper getExistingFileHelper() {
		return existingFileHelper;
	}

	/**
	 * Forge hands datagen a lookup over all registries. Nothing consumes it here because
	 * the event is never fired; returning null would only matter if datagen ran.
	 */
	public HolderLookup.Provider getLookupProvider() {
		throw new UnsupportedOperationException(
				"Datagen is not part of this port: generated resources are shipped in the jar");
	}

	public boolean includeClient() {
		return true;
	}

	public boolean includeServer() {
		return true;
	}

}
