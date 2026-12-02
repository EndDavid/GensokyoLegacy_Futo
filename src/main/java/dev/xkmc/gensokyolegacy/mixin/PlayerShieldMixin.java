package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Posts {@code ShieldBlockEvent} for players.
 *
 * <p>A blocked hit never reaches {@code LivingEntity.hurt}: {@code Player.hurt} answers the shield
 * question itself, so the player path needs its own hook.
 */
@Mixin(Player.class)
public abstract class PlayerShieldMixin {

	@Inject(method = "hurt", at = @At("HEAD"), require = 0)
	private void gensokyolegacy$shieldBlock(DamageSource source, float amount,
											CallbackInfoReturnable<Boolean> cir) {
		Player self = (Player) (Object) this;
		if (source == null || amount <= 0) return;
		if (!self.isBlocking() || !self.isDamageSourceBlocked(source)) return;
		dev.xkmc.gensokyolegacy.init.P2Counters.shield++;
		MinecraftForge.EVENT_BUS.post(new ShieldBlockEvent((LivingEntity) self, source, amount));
	}

}
