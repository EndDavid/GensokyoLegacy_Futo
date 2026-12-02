package dev.xkmc.gensokyolegacy.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraftforge.common.capabilities.CapabilityStore;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Capability NBT for chunks.
 *
 * <p>Vanilla's {@code ChunkSerializer.read} returns a {@link ProtoChunk}, which has no
 * capabilities yet; the real {@link LevelChunk} is built later by the promotion constructor.
 * Forge patched {@code read} to return a {@code ChunkAccess} and wrote the data straight in.
 * Here the tag is stashed and applied at promotion instead — see {@link LevelChunkMixin}.
 */
public final class ChunkCaps {

	/** NBT read from disk, waiting for its ProtoChunk to become a LevelChunk. */
	private static final Map<ProtoChunk, CompoundTag> PENDING =
			Collections.synchronizedMap(new IdentityHashMap<>());

	private ChunkCaps() {
	}

	public static CompoundTag save(LevelChunk chunk) {
		CompoundTag caps = new CompoundTag();
		for (Map.Entry<net.minecraft.resources.ResourceLocation,
				net.minecraftforge.common.capabilities.ICapabilityProvider> e :
				CapabilityStore.providers(chunk).entrySet()) {
			if (e.getValue() instanceof ICapabilitySerializable<?> serializable)
				caps.put(e.getKey().toString(), serializable.serializeNBT());
		}
		return caps;
	}

	public static void stash(ProtoChunk chunk, CompoundTag caps) {
		PENDING.put(chunk, caps);
	}

	/** Called from the promotion constructor; applies and clears the stashed tag. */
	public static void applyPending(ProtoChunk proto, LevelChunk chunk) {
		CompoundTag caps = PENDING.remove(proto);
		if (caps == null || caps.isEmpty()) return;
		CapabilityStore.ensureAttached(chunk);
		for (Map.Entry<net.minecraft.resources.ResourceLocation,
				net.minecraftforge.common.capabilities.ICapabilityProvider> e :
				CapabilityStore.providers(chunk).entrySet()) {
			if (!(e.getValue() instanceof ICapabilitySerializable<?> serializable)) continue;
			CompoundTag data = caps.getCompound(e.getKey().toString());
			if (!data.isEmpty()) serializable.deserializeNBT(data);
		}
	}

}
