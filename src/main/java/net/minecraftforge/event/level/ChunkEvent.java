package net.minecraftforge.event.level;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.eventbus.api.Event;

/** Chunk lifecycle / tracking events. */
public class ChunkEvent extends Event {

	private final LevelAccessor level;
	private final ChunkAccess chunk;

	public ChunkEvent(LevelAccessor level, ChunkAccess chunk) {
		this.level = level;
		this.chunk = chunk;
	}

	public LevelAccessor getLevel() {
		return level;
	}

	public ChunkAccess getChunk() {
		return chunk;
	}

	public static class Load extends ChunkEvent {

		public Load(LevelAccessor level, ChunkAccess chunk) {
			super(level, chunk);
		}

	}

	public static class Unload extends ChunkEvent {

		public Unload(LevelAccessor level, ChunkAccess chunk) {
			super(level, chunk);
		}

	}

}
