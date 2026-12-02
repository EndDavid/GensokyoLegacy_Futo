package dev.xkmc.gensokyolegacy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.xkmc.gensokyolegacy.content.entity.foundation.ISleepOffsetEntity;
import dev.xkmc.gensokyolegacy.event.CommonEventBridges;
import dev.xkmc.gensokyolegacy.event.MixinHookHandlers;
import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.gensokyolegacy.util.LavaEffectsHelper;
import dev.xkmc.gensokyolegacy.util.LavaSwimHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import io.github.fabricators_of_create.porting_lib.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

	@Shadow
	public abstract boolean hasEffect(MobEffect effect);

	/** The use-item countdown; the Tick event may shorten it (FOODIE's accelerated eating). */
	@Shadow
	protected int useItemRemaining;

	// ---- Forge's living events: use item, jump, tick, floating gravity ----
	// 1.20.1 vanilla has no Forge hooks, so each one is posted from the method Forge patched.

	@Inject(at = @At("HEAD"), method = "startUsingItem", cancellable = true)
	public void gensokyolegacy$useItemStart(InteractionHand hand, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (CommonEventBridges.postUseItemStart(self, hand)) ci.cancel();
	}

	@Inject(at = @At("HEAD"), method = "updateUsingItem", cancellable = true)
	public void gensokyolegacy$useItemTick(ItemStack stack, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		int remaining = CommonEventBridges.postUseItemTick(self, stack, self.getUsedItemHand(),
				self.getUseItemRemainingTicks());
		if (remaining < 0) {
			// Forge stopped the use when the Tick event was cancelled (stun)
			self.stopUsingItem();
			ci.cancel();
			return;
		}
		if (remaining != useItemRemaining) useItemRemaining = remaining;
	}

	// After vanilla wrote the jump impulse: the stun handler cancels the jump by zeroing the
	// delta movement it reads from the event entity.
	@Inject(at = @At("RETURN"), method = "jumpFromGround")
	public void gensokyolegacy$jump(CallbackInfo ci) {
		CommonEventBridges.postJump((LivingEntity) (Object) this);
	}

	@Inject(at = @At("HEAD"), method = "tick")
	public void gensokyolegacy$tickStart(CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		CommonEventBridges.postLivingTick(self);
		CommonEventBridges.updateFloatingGravity(self);
	}

	@Inject(at = @At("HEAD"), method = "setPosToBed", cancellable = true, require = 0)
	public void gensokyolegacy$setPosToBed(BlockPos pos, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		// Vanilla hardcodes 0.6875 (vanilla mattress top 9/16 + 2/16 gap);
		// our beds are flat, so ask the entity for its own sleep height.
		if (self instanceof ISleepOffsetEntity e) {
			e.setPosToBedImpl(pos);
			ci.cancel();
		}
	}

	@Inject(at = @At("HEAD"), method = "canBeSeenAsEnemy", cancellable = true)
	public void gensokyolegacy$canBeSeenAsEnemy$unconscious(CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self instanceof Player player && hasEffect(GLEffects.UNCONSCIOUS.value())) {
			cir.setReturnValue(false);
		}
	}

	@Inject(at = @At("HEAD"), method = "canAttack", cancellable = true)
	public void gensokyolegacy$canAttack$stun(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
		if (hasEffect(GLEffects.STUN.value())) {
			cir.setReturnValue(false);
		}
	}

	// The floating effect's gravity is no longer hooked here: 1.20.1's travel() reads Porting Lib's
	// ENTITY_GRAVITY attribute (the old WrapOperation target never existed, so it silently did
	// nothing). CommonEventBridges.updateFloatingGravity keeps one ADDITION modifier on that
	// attribute from the tick hook above instead.

	@WrapOperation(method = "getFrictionInfluencedSpeed", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getFlyingSpeed()F"))
	public float gensokyoLegacy$flyingSpeed(LivingEntity instance, Operation<Float> original) {
		return MixinHookHandlers.getFlyingSpeed(instance, original.call(instance));
	}

	@WrapOperation(method = "dropFromLootTable", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;JLjava/util/function/Consumer;)V"))
	public void gensokyoLegacy$dropIncrease(LootTable instance, LootParams params, long seed, Consumer<ItemStack> output, Operation<Void> original, @Local(argsOnly = true) DamageSource source) {
		MixinHookHandlers.alterDrops(source, seed, output, (s, c) -> original.call(instance, params, s, c));
	}

	// 1.20.1 keeps the jump/sink defaults on IForgeLivingEntity, which Mixin 0.8.5 cannot inject into.
	// Declaring them here overrides the defaults for LivingEntity and every subclass.
	public void jumpInFluid(FluidType type) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (type == ForgeMod.LAVA_TYPE.get()) {
			LavaSwimHelper.jumpInLava(self);
			return;
		}
		double y = 0.04F * self.getAttributeValue(ForgeMod.SWIM_SPEED.value());
		self.setDeltaMovement(self.getDeltaMovement().add(0, y, 0));
	}

	public void sinkInFluid(FluidType type) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (type == ForgeMod.LAVA_TYPE.get()) {
			LavaSwimHelper.sinkInLava(self);
			return;
		}
		double y = -0.04F * self.getAttributeValue(ForgeMod.SWIM_SPEED.value());
		self.setDeltaMovement(self.getDeltaMovement().add(0, y, 0));
	}

	/**
	 * Lava swim, part 1: Forge replaced both {@code jumpInLiquid(tag)} calls in
	 * {@code LivingEntity#aiStep} with {@code jumpInFluid(fluidType)}, whose default implementation
	 * uses {@code 0.04 * SWIM_SPEED} (and the upstream lava multiplier). Lava is the only fluid the
	 * port maps, water is left exactly as vanilla. The two call sites share this target: the lava one
	 * is wrapped here, the water one falls through to the original.
	 */
	@WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;jumpInLiquid(Lnet/minecraft/tags/TagKey;)V"))
	public void gensokyolegacy$aiStep$jumpInLiquid(LivingEntity instance, TagKey<Fluid> tag, Operation<Void> original) {
		if (tag == FluidTags.LAVA) {
			LavaSwimHelper.jumpInLava(instance);
			return;
		}
		original.call(instance, tag);
	}

	@WrapOperation(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V", ordinal = 1))
	public void gensokyolegacy$travel$lavaSwim(LivingEntity instance, float v, Vec3 vec3, Operation<Void> original) {
		v = LavaEffectsHelper.lavaSwim(instance, v);
		original.call(instance, v, vec3);
	}

}
