package dev.xkmc.gensokyolegacy.compat;

import net.minecraft.nbt.CompoundTag;

/**
 * Implemented on every entity by the capability mixin; carries Forge's {@code ForgeData}.
 *
 * <p>Lives outside the mixin package on purpose: mixin owns that package and refuses to load a
 * non-mixin class from it.
 */
public interface ForgeDataHolder {

	CompoundTag gensokyolegacy$forgeData();

}
