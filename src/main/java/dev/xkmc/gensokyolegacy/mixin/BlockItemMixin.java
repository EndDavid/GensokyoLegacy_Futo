package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.CommonEventBridges;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Posts {@code BlockEvent.EntityPlaceEvent} before a block item places its block.
 *
 * <p>Forge fired the event from the patched {@code BlockItem#place}. The check is at HEAD so a
 * cancelled event never lets the block reach the world (that is what the stun lock needs); the
 * event therefore carries the clicked position and the state that is about to be replaced rather
 * than the placement state Forge reported after placing.
 */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {

	@Inject(at = @At("HEAD"), method = "place", cancellable = true)
	public void gensokyolegacy$placeBlock(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
		Player player = context.getPlayer();
		if (player == null) return;
		BlockState state = context.getLevel().getBlockState(context.getClickedPos());
		if (CommonEventBridges.postPlace(context.getLevel(), context.getClickedPos(), state, player)) {
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}

}
