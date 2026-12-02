package net.minecraftforge.common.capabilities;

import net.minecraft.core.Direction;
import net.minecraftforge.common.util.LazyOptional;

/**
 * An object that can hand out capabilities. On Forge this interface is patched into
 * {@code Entity} / {@code Level} / {@code LevelChunk} / {@code BlockEntity}; this port does not
 * touch vanilla classes, so {@link CapabilityStore} resolves providers instead and this
 * interface only describes a provider.
 */
public interface ICapabilityProvider {

	default <T> LazyOptional<T> getCapability(Capability<T> capability) {
		return getCapability(capability, null);
	}

	<T> LazyOptional<T> getCapability(Capability<T> capability, Direction side);

}
