package net.minecraftforge.event.entity.player;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Player interaction events, the Forge contract every click path speaks.
 *
 * <p>Each carries a {@link Result} that the bridge maps onto the vanilla {@link InteractionResult}:
 * {@code DENY} stops the interaction, {@code DEFAULT} lets vanilla run, and
 * {@code SUCCESS}/{@code PASS} short-circuit with the corresponding result.
 */
@Cancelable
public class PlayerInteractEvent extends PlayerEvent {

	protected final InteractionHand hand;
	protected final BlockPos pos;
	protected final Direction face;
	protected Result useBlock = Result.DEFAULT;
	protected Result useItem = Result.DEFAULT;

	protected PlayerInteractEvent(Player player, InteractionHand hand, BlockPos pos, Direction face) {
		super(player);
		this.hand = hand;
		this.pos = pos;
		this.face = face;
	}

	public InteractionHand getHand() {
		return hand;
	}

	public ItemStack getItemStack() {
		return player.getItemInHand(hand);
	}

	public BlockPos getPos() {
		return pos;
	}

	public Direction getFace() {
		return face;
	}

	public Result getUseBlock() {
		return useBlock;
	}

	public void setUseBlock(Result result) {
		this.useBlock = result;
	}

	public Result getUseItem() {
		return useItem;
	}

	public void setUseItem(Result result) {
		this.useItem = result;
	}

	public Level getLevel() {
		return player.level();
	}

	private net.minecraft.world.InteractionResult cancellationResult = net.minecraft.world.InteractionResult.PASS;

	/** Forge let handlers say what the interaction should return when cancelled. */
	public void setCancellationResult(net.minecraft.world.InteractionResult result) {
		this.cancellationResult = result;
	}

	public net.minecraft.world.InteractionResult getCancellationResult() {
		return cancellationResult;
	}

	public enum Result {
		DENY,
		DEFAULT,
		SUCCESS,
		PASS
	}

	public static class RightClickBlock extends PlayerInteractEvent {

		private final Vec3 hitVec;

		public RightClickBlock(Player player, InteractionHand hand, BlockPos pos, Direction face, Vec3 hitVec) {
			super(player, hand, pos, face);
			this.hitVec = hitVec;
		}

		public Vec3 getHitVec() {
			return hitVec;
		}

	}

	public static class RightClickItem extends PlayerInteractEvent {

		public RightClickItem(Player player, InteractionHand hand) {
			super(player, hand, BlockPos.ZERO, Direction.UP);
		}

	}

	public static class LeftClickBlock extends PlayerInteractEvent {

		private final net.minecraft.world.level.block.state.BlockState state;

		public LeftClickBlock(Player player, BlockPos pos, Direction face,
							  net.minecraft.world.level.block.state.BlockState state) {
			super(player, InteractionHand.MAIN_HAND, pos, face);
			this.state = state;
		}

		public net.minecraft.world.level.block.state.BlockState getBlockState() {
			return state;
		}

	}

	public static class LeftClickEmpty extends PlayerInteractEvent {

		public LeftClickEmpty(Player player) {
			super(player, InteractionHand.MAIN_HAND, BlockPos.ZERO, Direction.UP);
		}

	}

	public static class EntityInteract extends PlayerInteractEvent {

		protected final Entity target;

		public EntityInteract(Player player, InteractionHand hand, Entity target) {
			super(player, hand, target.blockPosition(), Direction.UP);
			this.target = target;
		}

		public Entity getTarget() {
			return target;
		}

	}

	public static class EntityInteractSpecific extends EntityInteract {

		private final Vec3 localPos;

		public EntityInteractSpecific(Player player, InteractionHand hand, Entity target, Vec3 localPos) {
			super(player, hand, target);
			this.localPos = localPos;
		}

		public Vec3 getLocalPos() {
			return localPos;
		}

	}

}
