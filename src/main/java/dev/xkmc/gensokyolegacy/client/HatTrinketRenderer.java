package dev.xkmc.gensokyolegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.client.TrinketRenderer;
import dev.xkmc.gensokyolegacy.content.client.model.TouhouHatRenderer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Draws a hat worn in a trinket slot with its real model.
 *
 * <p>Upstream registered {@code TouhouHatRenderer} as a curios renderer for exactly this. Without a
 * {@link TrinketRenderer}, Trinkets falls back to drawing the item model — a flat icon pinned to the
 * entity — so a hat worn there showed as a flat sprite while the head-slot copy (if any) was the 3D
 * model.
 */
public class HatTrinketRenderer implements TrinketRenderer {

	public static final HatTrinketRenderer INSTANCE = new HatTrinketRenderer();

	@Override
	@SuppressWarnings({"unchecked", "rawtypes"})
	public void render(ItemStack stack, SlotReference slot, EntityModel<? extends LivingEntity> parent, PoseStack pose,
					   MultiBufferSource buffer, int light, LivingEntity entity, float limbSwing,
					   float limbSwingAmount, float partial, float ageInTicks,
					   float netHeadYaw, float headPitch) {
		if (!(parent instanceof HumanoidModel humanoid)) return;
		TouhouHatRenderer.renderHat(stack, entity, humanoid, pose, buffer, light, true);
	}

}
