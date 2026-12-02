package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.CommonEventBridges;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityFallMixin {

	@Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
	private void gensokyolegacy$fall(float distance, float multiplier, DamageSource source,
									  CallbackInfoReturnable<Boolean> cir) {
		if (CommonEventBridges.postFall((LivingEntity) (Object) this, distance)) {
			cir.setReturnValue(false);
		}
	}

}
