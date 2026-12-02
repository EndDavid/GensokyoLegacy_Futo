package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Posts {@code MobEffectEvent.Applicable} and {@code MobEffectEvent.Expired}. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityEffectMixin {

	@Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
			at = @At("HEAD"), cancellable = true, require = 0)
	private void gensokyolegacy$applicable(MobEffectInstance effect, Entity source,
										   CallbackInfoReturnable<Boolean> cir) {
		if (effect == null) return;
		dev.xkmc.gensokyolegacy.init.P2Counters.applicable++;
		var event = new MobEffectEvent.Applicable((LivingEntity) (Object) this, effect);
		MinecraftForge.EVENT_BUS.post(event);
		if (event.getResult() == Event.Result.DENY) cir.setReturnValue(false);
	}

	@Inject(method = "onEffectRemoved", at = @At("HEAD"), require = 0)
	private void gensokyolegacy$expired(MobEffectInstance effect, CallbackInfo ci) {
		if (effect == null) return;
		// a positive duration means something removed it early; only a spent one expired
		if (effect.getDuration() > 0) return;
		dev.xkmc.gensokyolegacy.init.P2Counters.expired++;
		MinecraftForge.EVENT_BUS.post(new MobEffectEvent.Expired((LivingEntity) (Object) this, effect));
	}

}
