package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.CommonEventBridges;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class LivingEntityKnockbackMixin {

	@Inject(method = "knockback", at = @At("HEAD"), cancellable = true)
	private void gensokyolegacy$knockback(double strength, double x, double z, CallbackInfo ci) {
		if (CommonEventBridges.postKnockback((LivingEntity) (Object) this, strength, x, z)) ci.cancel();
	}

}
