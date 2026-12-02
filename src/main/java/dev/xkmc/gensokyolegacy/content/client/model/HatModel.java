package dev.xkmc.gensokyolegacy.content.client.model;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public record HatModel(ModelLayerLocation loc) implements IClientItemExtensions {

	@javax.annotation.Nullable
	public HumanoidModel<?> getHumanoidArmorModel(LivingEntity living, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> defaultModel) {
		try {
			EntityModelSet models = Minecraft.getInstance().getEntityModels();
			ModelPart root = models.bakeLayer(loc);
			root.getAllParts().forEach(e -> e.skipDraw = true);
			var hat = root.getChild("head").getChild("hat");
			hat.getAllParts().forEach(e -> e.skipDraw = false);
			return new HumanoidModel<>(root);
		} catch (Throwable t) {
			// A broken/missing layer must not take the whole entity render down with it.
			org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
					.error("Could not bake hat layer {}", loc, t);
			return null;
		}
	}

}
