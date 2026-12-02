package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts {@code AttackEntityEvent} and {@code CriticalHitEvent}. */
@Mixin(Player.class)
public abstract class PlayerAttackMixin {

	@Inject(method = "attack", at = @At("HEAD"), cancellable = true, require = 0)
	private void gensokyolegacy$attackEntity(Entity target, CallbackInfo ci) {
		if (target == null) return;
		dev.xkmc.gensokyolegacy.init.P2Counters.attack++;
		var event = new AttackEntityEvent((Player) (Object) this, target);
		MinecraftForge.EVENT_BUS.post(event);
		if (event.isCanceled()) ci.cancel();
	}

	/**
	 * The 1.5 multiplier is applied only inside the vanilla critical branch, so reaching this
	 * constant means the hit is a critical one. Handlers can scale or suppress it.
	 */
	@ModifyConstant(method = "attack", constant = @Constant(floatValue = 1.5F), require = 0)
	private float gensokyolegacy$criticalHit(float constant, Entity target) {
		Player self = (Player) (Object) this;
		dev.xkmc.gensokyolegacy.init.P2Counters.crit++;
		var event = new CriticalHitEvent(self, target, 0, true, constant);
		MinecraftForge.EVENT_BUS.post(event);
		if (event.isCanceled()) return 1.0F;
		return event.getDamageMultiplier();
	}

}
