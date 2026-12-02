package dev.xkmc.gensokyolegacy.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.xkmc.gensokyolegacy.client.model.SeparateTransformsBaked;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Applies Fabric's replacement for Forge's {@code SeparateTransformsModel.Baked#applyTransform}:
 * before any display transform is applied, swap the model for the one registered for this display
 * context. Because the swap happens before {@code getTransforms().getTransform(ctx)}, the selected
 * model's own transforms are used, which is exactly Forge's per-perspective behaviour.
 *
 * <p>{@code renderStatic} funnels into {@code render}, so one injection covers in-hand, item frame,
 * dropped item, GUI and block-entity item rendering.
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {

	@ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, index = 8)
	private BakedModel gensokyoLegacy$selectSeparateTransformsPerspective(
			BakedModel model, @Local(argsOnly = true) ItemDisplayContext ctx) {
		return model instanceof SeparateTransformsBaked separate
				? separate.perspective(ctx)
				: model;
	}

}
