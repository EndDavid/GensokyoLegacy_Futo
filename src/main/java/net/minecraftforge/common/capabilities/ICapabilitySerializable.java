package net.minecraftforge.common.capabilities;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * A provider whose contents can round-trip through NBT. Forge attached these to entities so
 * the capability data lands in the entity's {@code ForgeCaps} tag.
 */
public interface ICapabilitySerializable<T extends Tag> extends ICapabilityProvider {

	CompoundTag serializeNBT();

	void deserializeNBT(CompoundTag nbt);

}
