package dev.xkmc.gensokyolegacy.content.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.gensokyolegacy.content.item.character.StrangeGlassesItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the strange glasses worn in the vanilla head slot. Upstream only had the Curios renderer and
 * let Forge's {@code CustomHeadLayer} draw the head slot; the model comes from the hidden
 * {@code strange_glasses_head} item so the real item keeps its flat icon.
 */
public class StrangeGlassesLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {

	public StrangeGlassesLayer(RenderLayerParent<T, M> renderer) {
		super(renderer);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffer, int light, T entity,
					   float swing, float swingAmp, float partial, float age, float yaw, float pitch) {
		ItemStack stack = entity.getItemBySlot(EquipmentSlot.HEAD);
		if (!(stack.getItem() instanceof StrangeGlassesItem)) return;
		if (entity.isInvisible() && !Minecraft.getInstance().shouldEntityAppearGlowing(entity)) return;
		dev.xkmc.gensokyolegacy.client.StrangeGlassesRenderer.renderOnHead(entity,
				getParentModel(), pose, buffer, light);
	}

}
