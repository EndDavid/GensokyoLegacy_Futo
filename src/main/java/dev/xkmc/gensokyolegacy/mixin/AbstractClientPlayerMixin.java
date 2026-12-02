package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.ClientEventBridges;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Posts {@code ComputeFovModifierEvent} where Forge posted it: at the end of the local player's
 * field-of-view computation. The anchor uses it to borrow the bow's zoom ramp while charging.
 */
@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin {

	@Inject(at = @At("RETURN"), method = "getFieldOfViewModifier", cancellable = true)
	private void gensokyolegacy$fovModifier(CallbackInfoReturnable<Float> cir) {
		AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
		cir.setReturnValue(ClientEventBridges.postFov(self, cir.getReturnValue()));
	}

}
