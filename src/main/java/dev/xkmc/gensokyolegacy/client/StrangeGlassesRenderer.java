package dev.xkmc.gensokyolegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.client.TrinketRenderer;
import dev.xkmc.gensokyolegacy.content.client.model.HeadItemRenderer;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the strange glasses on the wearer's head, in both the {@code head/face} trinket slot and the
 * vanilla head armour slot.
 *
 * <p>Upstream's {@code StrangeGlassesRenderer} was a Curios renderer that called
 * {@link HeadItemRenderer}: snap to the head bone, {@code CustomHeadLayer#translateToHead}, then draw
 * the item model in the {@code HEAD} display context. Upstream's glasses item model was Forge's
 * {@code separate_transforms} model (flat icon for the gui, {@code custom/strange_glasses_head} for
 * the head), and {@code translateToHead} plus that model's {@code display.head} transform are what
 * put the geometry on the eyes.
 *
 * <p>The port has no {@code separate_transforms} loader, so the split is done with two item models
 * instead: the real glasses item keeps the flat icon (inventory) and the hidden
 * {@code strange_glasses_head} item's model is {@code custom/strange_glasses_head} — the same
 * geometry file, with the same {@code display.head} transform. Only the stack passed to
 * {@link HeadItemRenderer} differs from upstream; pose pipeline and transform are upstream's.
 */
public class StrangeGlassesRenderer implements TrinketRenderer {

	public static final StrangeGlassesRenderer INSTANCE = new StrangeGlassesRenderer();

	private static final ItemStack HEAD_MODEL = new ItemStack(GLItems.STRANGE_GLASSES_HEAD.get());

	/**
	 * Renders the glasses geometry on the head. Shared by the trinket renderer and the
	 * {@code StrangeGlassesLayer} that covers the vanilla head armour slot.
	 */
	public static void renderOnHead(LivingEntity entity, EntityModel<?> parent,
									PoseStack pose, MultiBufferSource buffer, int light) {
		HeadItemRenderer.render(HEAD_MODEL, entity, parent, pose, buffer, light);
	}

	@Override
	public void render(ItemStack stack, SlotReference slot, EntityModel<? extends LivingEntity> parent,
					   PoseStack pose, MultiBufferSource buffer, int light, LivingEntity entity,
					   float limbSwing, float limbSwingAmount, float partial, float ageInTicks,
					   float netHeadYaw, float headPitch) {
		renderOnHead(entity, parent, pose, buffer, light);
	}

}
