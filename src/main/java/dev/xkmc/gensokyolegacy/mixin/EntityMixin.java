package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.content.entity.foundation.DamageRefactorEntity;
import dev.xkmc.gensokyolegacy.event.CommonEventBridges;
import dev.xkmc.gensokyolegacy.util.LavaSwimHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {

	@Inject(at = @At("HEAD"), method = "setRemoved")
	public void gensokyolegacy$setRemoved(Entity.RemovalReason reason, CallbackInfo ci) {
		Object self = this;
		if (self instanceof DamageRefactorEntity e) {
			e.onRemove(reason);
		}
	}

	// ---- lava swim (behaviour-level port of Forge's canSwimInFluidType(LAVA_TYPE)) ----

	/**
	 * Forge's {@code Entity#updateSwimming} accepts any fluid the entity can swim in:
	 * <pre>
	 * if (isSwimming()) setSwimming(isSprinting() &amp;&amp; (isInWater() || isInFluidType(canSwim)) &amp;&amp; !isPassenger());
	 * else             setSwimming(isSprinting() &amp;&amp; (isUnderWater() || canStartSwimming()) &amp;&amp; !isPassenger());
	 * </pre>
	 * The port answers {@code canSwimInFluidType(FLUID)} only for lava ({@link LavaSwimHelper}), and
	 * lava is never water, so here the branch reduces to the predicates below. Cancelling is safe:
	 * the injection only fires when the entity is actually inside lava and may swim there; anything
	 * else falls through to vanilla. {@code Player} overrides this method, but its override delegates
	 * to {@code super.updateSwimming()} unless the player is flying, which is what Forge does too.
	 */
	@Inject(at = @At("HEAD"), method = "updateSwimming", cancellable = true)
	public void gensokyolegacy$lavaSwim$updateSwimming(CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (self instanceof LivingEntity le && LavaSwimHelper.swimsInLava(le)) {
			boolean swimming = self.isSwimming()
					? self.isSprinting() && !self.isPassenger()
					: self.isSprinting() && LavaSwimHelper.canStartSwimmingInLava(le) && !self.isPassenger();
			self.setSwimming(swimming);
			ci.cancel();
		}
	}

	/**
	 * Forge also patches {@code Entity#isVisuallyCrawling} to
	 * {@code isVisuallySwimming() && !isInWater() && !isInFluidType(canSwim)}: a lava swimmer keeps
	 * the SWIMMING pose but must not be treated as crawling (which would slow the player's input).
	 */
	@Inject(at = @At("HEAD"), method = "isVisuallyCrawling", cancellable = true)
	public void gensokyolegacy$lavaSwim$isVisuallyCrawling(CallbackInfoReturnable<Boolean> cir) {
		Entity self = (Entity) (Object) this;
		if (self instanceof LivingEntity le && LavaSwimHelper.swimsInLava(le)) {
			cir.setReturnValue(false);
		}
	}

	/**
	 * Posts {@code EntityTravelToDimensionEvent} before the entity is recreated in the target level,
	 * the site Forge patched. Cancelling returns {@code null}, the same "did not travel" answer
	 * vanilla gives when no portal links the dimensions; {@code IDimensionBoundEntity} relies on it
	 * to stay in its level.
	 *
	 * <p>Players override {@code changeDimension} on {@code ServerPlayer} and never reach this
	 * injection, which matches the event's Forge contract (non-player entities only).
	 */
	@Inject(at = @At("HEAD"), method = "changeDimension", cancellable = true)
	public void gensokyolegacy$travelToDimension(ServerLevel target, CallbackInfoReturnable<Entity> cir) {
		Entity self = (Entity) (Object) this;
		if (CommonEventBridges.postTravelToDimension(self, target.dimension())) {
			cir.setReturnValue(null);
		}
	}

}
