package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.ClientEventBridges;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Posts {@code ViewportEvent.RenderFog} where Forge posted it: once the fog data for the frame has
 * been computed. The lava-affinity handler answers by cancelling the fog setup with a far plane of
 * 24 blocks, which is applied in the bridge because 1.20.1's setup already wrote the values.
 */
@Mixin(FogRenderer.class)
public class FogRendererMixin {

	@Inject(at = @At("RETURN"), method = "setupFog(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/FogRenderer$FogMode;FZF)V")
	private static void gensokyolegacy$renderFog(Camera camera, FogRenderer.FogMode mode, float renderDistance,
												 boolean nearFog, float partialTick, CallbackInfo ci) {
		ClientEventBridges.postRenderFog(camera, mode, partialTick);
	}

}
