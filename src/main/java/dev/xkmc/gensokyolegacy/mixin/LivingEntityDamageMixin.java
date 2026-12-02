package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Damage bridge (registry item B1): the entry points Forge patched into {@code LivingEntity}.
 *
 * <p>{@code LivingAttackEvent} fires at the head of {@code hurt} and can veto the hit;
 * {@code LivingHurtEvent} then adjusts the incoming amount before vanilla's armour step;
 * {@code LivingDamageEvent} runs at the head of {@code actuallyHurt} with the post-armour amount;
 * {@code LivingDeathEvent} fires at the head of {@code die}.
 *
 * <p>Known deviation from Forge: Forge computes armour/absorption first and fires
 * {@code LivingHurtEvent} on the reduced amount. Here the hook sits before vanilla's reduction
 * (the reduction happens inside {@code actuallyHurt}), so handlers see the raw amount. The order
 * of the three events is preserved; refining the split needs a runtime check against real damage
 * values — tracked in {@code docs/04-compat-registry.md} B1.
 */
@Mixin(LivingEntity.class)
public class LivingEntityDamageMixin {

	@Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
	private void gensokyolegacy$livingAttack(DamageSource source, float amount,
											 CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		LivingAttackEvent event = new LivingAttackEvent(self, source, amount);
		MinecraftForge.EVENT_BUS.post(event);
		if (event.isCanceled()) cir.setReturnValue(false);
	}

	/** Second argument of {@code hurt}: the damage amount. */
	@ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float gensokyolegacy$livingHurt(float amount, DamageSource source) {
		return ForgeHooks.onLivingHurt((LivingEntity) (Object) this, source, amount);
	}

	@ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float gensokyolegacy$livingDamage(float amount, DamageSource source) {
		return ForgeHooks.onLivingDamage((LivingEntity) (Object) this, source, amount);
	}

	@Inject(method = "die", at = @At("HEAD"), cancellable = true)
	private void gensokyolegacy$livingDeath(DamageSource source, CallbackInfo ci) {
		LivingDeathEvent event = new LivingDeathEvent((LivingEntity) (Object) this, source);
		MinecraftForge.EVENT_BUS.post(event);
		if (event.isCanceled()) ci.cancel();
	}

}
