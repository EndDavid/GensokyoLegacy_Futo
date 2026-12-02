package dev.xkmc.l2serial.serialization.custom_handler;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/**
 * Registry member serialized by {@link ResourceLocation} everywhere, wire included.
 * Unlike {@link RLClassHandler} it never relies on numeric ids matching on both sides.
 */
public class StringRLClassHandler<T> extends StringClassHandler<T> {

	public StringRLClassHandler(Class<T> cls, Supplier<Registry<T>> reg) {
		super(cls, s -> reg.get().get(new ResourceLocation(s)), t -> reg.get().getKey(t).toString());
	}

}
