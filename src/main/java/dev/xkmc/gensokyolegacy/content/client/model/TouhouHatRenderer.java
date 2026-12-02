package dev.xkmc.gensokyolegacy.content.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xkmc.gensokyolegacy.content.item.character.TouhouHatItem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Renders a touhou hat, shared by the vanilla head-slot layer ({@link TouhouHatLayer}) and the
 * curios head-slot renderer. Vanilla {@code HumanoidArmorLayer} only renders {@code ArmorItem}.
 * <p>
 * Two geometries are supported: a {@code ModelPart} model from {@code IClientItemExtensions}, and
 * a hat that draws from its item model's head perspective ({@link TouhouHatItem#isModeledHat()}),
 * which goes through {@link HeadItemRenderer} like any other head-worn item.
 *
 * @see "doc/design/item/hats.md"
 */
public class TouhouHatRenderer {

	private static final java.util.Set<net.minecraft.world.item.Item> LOG_ONCE =
			java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

	public TouhouHatRenderer() {
	}

	/**
	 * Render one hat stack, copying the parent's {@code setupAnim} pose onto the hat model.
	 *
	 * @param followHead apply curios head rotations; the armor layer already inherits head pose
	 */
	public static void renderHat(ItemStack stack, LivingEntity entity, HumanoidModel<?> parent,
								 PoseStack pose, MultiBufferSource buffer, int light, boolean followHead) {
		if (!(stack.getItem() instanceof TouhouHatItem item)) return;
		if (LOG_ONCE.add(stack.getItem())) {
			org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
					"hat render {}: modeled={} clientModel={}", stack.getItem(),
					item.isModeledHat(),
					!IClientItemExtensions.of(stack).getClass().equals(IClientItemExtensions.DEFAULT.getClass()));
		}
		if (item.isModeledHat()) {
			// Fabric has no separate_transforms loader: the head perspective is a hidden holder item
			// whose model is upstream's custom/<name>_head geometry (see TouhouHatItem#getHeadModelStack).
			ItemStack headModel = item.getHeadModelStack();
			HeadItemRenderer.render(headModel != null ? headModel : stack, entity, parent, pose, buffer, light);
			return;
		}
		HumanoidModel<?> model = IClientItemExtensions.of(stack)
				.getHumanoidArmorModel(entity, stack, EquipmentSlot.HEAD, parent);
		if (model == null) {
			// No client model and not declared modelled: the hat still has to appear, so fall back to
			// drawing its item model in the head perspective (the armor layer stands down for it).
			HeadItemRenderer.render(stack, entity, parent, pose, buffer, light);
			return;
		}
		copyProperties(parent, model);
		if (followHead) {
			// Curios copied the head pose onto the wig model; the armor layer already inherits it,
			// so nothing to do here for the vanilla slot path.
		}
		String path = item.getArmorTexture(stack, entity, EquipmentSlot.HEAD, null);
		if (path == null) return;
		VertexConsumer vc = buffer.getBuffer(RenderType.armorCutoutNoCull(new ResourceLocation(path)));
		model.renderToBuffer(pose, vc, light, LivingEntityRenderer.getOverlayCoords(entity, 0), 1f, 1f, 1f, 1f);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void copyProperties(HumanoidModel<?> from, HumanoidModel<?> to) {
		((HumanoidModel) from).copyPropertiesTo(to);
	}

}