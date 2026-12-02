package net.minecraftforge.common;

import dev.xkmc.gensokyolegacy.compat.ForgeDataHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

/**
 * Forge attached a free-form {@link CompoundTag} to every entity ({@code net.minecraftforge.common.ForgeData.of(this)}),
 * saved under the {@code ForgeData} key. The tag lives on the entity through a mixin
 * ({@link ForgeDataHolder}) so it survives save/load exactly like Forge's.
 */
public final class ForgeData {

	/** Forge's NBT key; kept so saves stay readable by the Forge build. */
	public static final String KEY = "ForgeData";

	private ForgeData() {
	}

	public static CompoundTag of(Entity entity) {
		return ((ForgeDataHolder) entity).gensokyolegacy$forgeData();
	}

}
