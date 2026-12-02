package dev.xkmc.gensokyolegacy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.gensokyolegacy.event.ClientEventBridges;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Posts {@code RenderBlockScreenEffectEvent} before the fire and water overlays are drawn. The
 * lava-affinity handler cancels the fire one so a lava-immune entity does not burn on screen.
 *
 * <p>Known gap: the block overlay (the texture of the block the player's head is inside) is not
 * posted — vanilla reaches it through {@code renderTex}, which no longer has the block state, and
 * no listener uses that overlay type.
 */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {

	@Inject(at = @At("HEAD"), method = "renderFire", cancellable = true)
	private static void gensokyolegacy$fireOverlay(Minecraft minecraft, PoseStack poseStack, CallbackInfo ci) {
		if (ClientEventBridges.postBlockScreenEffect(RenderBlockScreenEffectEvent.OverlayType.FIRE,
				Blocks.FIRE.defaultBlockState())) {
			ci.cancel();
		}
	}

	@Inject(at = @At("HEAD"), method = "renderWater", cancellable = true)
	private static void gensokyolegacy$waterOverlay(Minecraft minecraft, PoseStack poseStack, CallbackInfo ci) {
		if (ClientEventBridges.postBlockScreenEffect(RenderBlockScreenEffectEvent.OverlayType.WATER,
				Blocks.WATER.defaultBlockState())) {
			ci.cancel();
		}
	}

}
