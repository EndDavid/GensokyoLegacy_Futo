package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.CommonEventBridges;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Posts {@code BlockEvent.BreakEvent} from the server-side break path.
 *
 * <p>Forge fired the event from the patched {@code ServerPlayerGameMode#destroyBlock}. Before this
 * hook the only posting site in the port was the anchor hook's own left-click path, so the stun
 * lock did not stop ordinary mining. The block is only removed after the event allowed it, so
 * cancelling really keeps the block.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

	@Shadow
	protected ServerLevel level;

	@Shadow
	@Final
	protected ServerPlayer player;

	@Inject(at = @At("HEAD"), method = "destroyBlock", cancellable = true)
	public void gensokyolegacy$breakBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		BlockState state = level.getBlockState(pos);
		if (CommonEventBridges.postBreak(level, pos, state, player)) {
			cir.setReturnValue(false);
		}
	}

}
