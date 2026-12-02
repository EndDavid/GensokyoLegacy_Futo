package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.ClientEventBridges;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Posts {@code InputEvent.InteractionKeyMappingTriggered} where Forge posted it: the two places a
 * click becomes an attack or a use. The head possession's client half cancels both so the body
 * behind the possessed camera neither attacks, uses nor swings while the camera is in a head.
 */
@Mixin(Minecraft.class)
public class MinecraftMixin {

	@Inject(at = @At("HEAD"), method = "startAttack", cancellable = true)
	private void gensokyolegacy$interactionAttack(CallbackInfoReturnable<Boolean> cir) {
		if (ClientEventBridges.postInteractionKey(true, InteractionHand.MAIN_HAND)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(at = @At("HEAD"), method = "startUseItem", cancellable = true)
	private void gensokyolegacy$interactionUse(CallbackInfo ci) {
		if (ClientEventBridges.postInteractionKey(false, InteractionHand.MAIN_HAND)) {
			ci.cancel();
		}
	}

}
