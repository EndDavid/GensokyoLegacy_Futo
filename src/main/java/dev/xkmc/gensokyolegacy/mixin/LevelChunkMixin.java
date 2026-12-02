package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.compat.ChunkCaps;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies chunk capabilities once a {@link ProtoChunk} is promoted to a real {@link LevelChunk}.
 *
 * <p>Vanilla's {@code ChunkSerializer.read} can only return the proto-chunk, so the NBT read from
 * disk is stashed by {@link ChunkSerializerMixin} and applied here. Descriptor checked against
 * the mapped jar: {@code <init>(ServerLevel, ProtoChunk, LevelChunk$PostLoadProcessor)}.
 */
@Mixin(LevelChunk.class)
public class LevelChunkMixin {

	@Inject(method = "<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ProtoChunk;Lnet/minecraft/world/level/chunk/LevelChunk$PostLoadProcessor;)V",
			at = @At("TAIL"))
	private void gensokyolegacy$applyChunkCaps(ServerLevel level, ProtoChunk proto, LevelChunk.PostLoadProcessor postLoad,
											   CallbackInfo ci) {
		ChunkCaps.applyPending(proto, (LevelChunk) (Object) this);
	}

}
