package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Posts {@code ShieldBlockEvent} when a shield would block the hit.
 *
 * <p>Checked at the head of {@code hurt}: the shield question is asked later inside vanilla, but the
 * same predicate reproduces it, and no in-tree handler cancels the event (they only react to the
 * block), so observing it here is enough.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityShieldMixin {

	@Inject(method = "hurt", at = @At("HEAD"), require = 0)
	private void gensokyolegacy$shieldBlock(DamageSource source, float amount,
											CallbackInfoReturnable<Boolean> cir) {
		dev.xkmc.gensokyolegacy.init.P2Counters.hurtSeen++;
		LivingEntity self = (LivingEntity) (Object) this;
		if (source == null || amount <= 0) return;
		if (!self.isBlocking() || !self.isDamageSourceBlocked(source)) return;
		dev.xkmc.gensokyolegacy.init.P2Counters.shield++;
		MinecraftForge.EVENT_BUS.post(new ShieldBlockEvent(self, source, amount));
	}

}
