package net.minecraftforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;

/** The small subset of Forge's client hooks the mod uses. */
public final class ForgeHooksClient {

	private ForgeHooksClient() {
	}

	/** Applies the model's display transform for {@code context}; equivalent to Forge's helper. */
	public static void handleCameraTransforms(PoseStack poseStack, BakedModel model, ItemDisplayContext context,
											  boolean leftHand) {
		ItemTransform transform = model.getTransforms().getTransform(context);
		transform.apply(leftHand, poseStack);
	}

}
