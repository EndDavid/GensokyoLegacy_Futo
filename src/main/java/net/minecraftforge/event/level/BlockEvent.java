package net.minecraftforge.event.level;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Block-scoped level events. Forge dispatched these from patched block/tool methods; the port
 * keeps the shapes so handlers compile, with the bridge posting them where a Fabric callback
 * has the same information.
 */
public class BlockEvent extends Event {

	private final LevelAccessor level;
	private final BlockPos pos;
	private final BlockState state;

	public BlockEvent(LevelAccessor level, BlockPos pos, BlockState state) {
		this.level = level;
		this.pos = pos;
		this.state = state;
	}

	public LevelAccessor getLevel() {
		return level;
	}

	public BlockPos getPos() {
		return pos;
	}

	public BlockState getState() {
		return state;
	}

	@Cancelable
	public static class BreakEvent extends BlockEvent {

		private final Player player;
		private int exp;

		/** Convenience form matching call sites that pass the level as a Level. */
		public BreakEvent(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, Player player,
						  int exp) {
			this((LevelAccessor) level, pos, state, player, exp);
		}

		public BreakEvent(LevelAccessor level, BlockPos pos, BlockState state, Player player, int exp) {
			super(level, pos, state);
			this.player = player;
			this.exp = exp;
		}

		public Player getPlayer() {
			return player;
		}

		public int getExpToDrop() {
			return exp;
		}

		public void setExpToDrop(int exp) {
			this.exp = exp;
		}

	}

	@Cancelable
	public static class EntityPlaceEvent extends BlockEvent {

		private final Entity entity;

		public EntityPlaceEvent(BlockState state, LevelAccessor level, BlockPos pos, Entity entity) {
			super(level, pos, state);
			this.entity = entity;
		}

		public Entity getEntity() {
			return entity;
		}

	}

}
