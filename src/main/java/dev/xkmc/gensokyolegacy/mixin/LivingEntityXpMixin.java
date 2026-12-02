package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Posts {@code LivingExperienceDropEvent} around the experience orb the death drop spawns. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityXpMixin {

	@Redirect(method = "dropExperience", require = 0,
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"))
	private void gensokyolegacy$experienceDrop(ServerLevel level, Vec3 pos, int amount) {
		var self = (LivingEntity) (Object) this;
		Player killer = self.getKillCredit() instanceof Player p ? p : null;
		dev.xkmc.gensokyolegacy.init.P2Counters.xpDrop++;
		var event = new LivingExperienceDropEvent(self, killer, amount, amount);
		MinecraftForge.EVENT_BUS.post(event);
		if (event.isCanceled()) return;
		int drop = event.getDroppedExperience();
		if (drop > 0) ExperienceOrb.award(level, pos, drop);
	}

}
