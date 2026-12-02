package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.CommonEventBridges;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityVisibilityMixin {

	@Inject(method = "getVisibilityPercent", at = @At("RETURN"), cancellable = true)
	private void gensokyolegacy$visibility(Entity lookingEntity, CallbackInfoReturnable<Double> cir) {
		double value = cir.getReturnValueD();
		double modifier = CommonEventBridges.postVisibility((LivingEntity) (Object) this, lookingEntity, value);
		if (modifier != value) cir.setReturnValue(modifier);
	}

}
