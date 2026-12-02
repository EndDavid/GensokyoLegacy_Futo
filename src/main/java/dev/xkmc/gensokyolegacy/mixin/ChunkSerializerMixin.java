package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.compat.ChunkCaps;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chunk capability persistence, the counterpart of Forge's {@code ChunkSerializer} patch.
 *
 * <p>Descriptors checked against the mapped 1.20.1 jar: {@code write(ServerLevel, ChunkAccess)}
 * returns {@code CompoundTag}, and {@code read(ServerLevel, PoiManager, ChunkPos, CompoundTag)}
 * returns {@code ProtoChunk} — not {@code ChunkAccess}, which is why loading is deferred.
 */
@Mixin(ChunkSerializer.class)
public class ChunkSerializerMixin {

	@Inject(method = "write", at = @At("RETURN"))
	private static void gensokyolegacy$saveCaps(ServerLevel level, ChunkAccess chunk,
												CallbackInfoReturnable<CompoundTag> cir) {
		if (!(chunk instanceof LevelChunk levelChunk)) return;
		CompoundTag caps = ChunkCaps.save(levelChunk);
		if (caps.isEmpty()) return;
		CompoundTag tag = cir.getReturnValue();
		if (tag != null) tag.put("ForgeCaps", caps);
	}

	@Inject(method = "read", at = @At("RETURN"))
	private static void gensokyolegacy$readCaps(ServerLevel level, PoiManager poiManager, ChunkPos pos,
												CompoundTag tag, CallbackInfoReturnable<ProtoChunk> cir) {
		if (!tag.contains("ForgeCaps")) return;
		ProtoChunk proto = cir.getReturnValue();
		if (proto != null) ChunkCaps.stash(proto, tag.getCompound("ForgeCaps"));
	}

}
