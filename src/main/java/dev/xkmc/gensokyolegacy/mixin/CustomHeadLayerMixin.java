package dev.xkmc.gensokyolegacy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.gensokyolegacy.content.item.character.TouhouHatItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops vanilla from drawing a hat as a flat item on the head.
 *
 * <p>{@code CustomHeadLayer} renders the head-slot item with {@code ItemInHandRenderer} for anything
 * that is <em>not</em> an {@code ArmorItem} (bytecode: it checks {@code ArmorItem} and then draws the
 * stack flat). Hats are {@code Equipable} but not {@code ArmorItem} — exactly like upstream, where
 * Forge's patch skips equippables — so without this the flat icon is drawn on top of the real hat
 * model, which {@code TouhouHatLayer} renders.
 */
@Mixin(CustomHeadLayer.class)
public class CustomHeadLayerMixin {


	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void gensokyolegacy$skipHat(PoseStack pose, MultiBufferSource buffer, int light,
										LivingEntity entity, float swing, float swingAmp,
										float partial, float age, float yaw, float pitch,
										CallbackInfo ci) {
		ItemStack stack = entity.getItemBySlot(EquipmentSlot.HEAD);
		// hats and the glasses both have a real model drawn by their own layer; without this the
		// flat icon is drawn on top of (or instead of) it
		if (stack.getItem() instanceof TouhouHatItem
				|| stack.getItem() instanceof dev.xkmc.gensokyolegacy.content.item.character.StrangeGlassesItem)
			ci.cancel();
	}

}
