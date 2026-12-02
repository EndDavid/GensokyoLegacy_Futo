package dev.xkmc.gensokyolegacy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xkmc.gensokyolegacy.content.entity.dolls.client.HeadPossession;
import dev.xkmc.gensokyolegacy.util.LavaSwimHelper;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {

	// ---- lava swim (behaviour-level port of Forge's canSwimInFluidType(LAVA_TYPE)) ----
	// Forge rewrote several isInWater() checks in LocalPlayer#aiStep to also accept "in a fluid the
	// entity can swim in". Here that only ever matters for lava with LAVA_AFFINITY / FIRE_RESISTANCE,
	// so the vanilla calls are wrapped with the lava test. The ordinals are the bytecode order of the
	// four isInWater() invocations in aiStep:
	//   0: if ((!isInWater() || isUnderWater()) && bl5 && keySprint.isDown())   (sprint start)
	//   1: || isInWater() && !isUnderWater()                                   (sprint stop, water)
	//   2: || !isInWater()  (inside if (isSwimming()))                         (sprint stop, swimming)
	//   3: if (isInWater() && shiftKeyDown && isAffectedByFluids())            (shift sink)

	/**
	 * Keep sprinting while swimming in lava: vanilla drops the sprint state whenever the swimming
	 * player is not in water, which would immediately clear the lava swim pose again. Forge's patch
	 * here is {@code !isInWater() && !isInFluidType(ft -> canSwimInFluidType(ft))}. Ordinal 1 (the
	 * "in water but not under water" sprint stop) is intentionally left alone, so a lava swimmer at
	 * the surface keeps vanilla's sprint behaviour (documented deviation).
	 */
	@WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isInWater()Z", ordinal = 2))
	public boolean gensokyolegacy$lavaSwim$keepSprint(LocalPlayer instance, Operation<Boolean> original) {
		return original.call(instance) || LavaSwimHelper.swimsInLava(instance);
	}

	/**
	 * Route the shift-sink through {@code sinkInFluid(LAVA)}: vanilla only calls
	 * {@code goDownInWater()} when {@code isInWater()}, so wrapping the condition makes the existing
	 * call reach the handler below while the player is in lava.
	 */
	@WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isInWater()Z", ordinal = 3))
	public boolean gensokyolegacy$lavaSwim$sinkCondition(LocalPlayer instance, Operation<Boolean> original) {
		return original.call(instance) || LavaSwimHelper.swimsInLava(instance);
	}

	/**
	 * Forge replaced {@code goDownInWater()} with {@code sinkInFluid(water ? WATER : fluidType)}.
	 * In lava that is the lava sink impulse (doubled by LAVA_AFFINITY); water keeps vanilla.
	 */
	@WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;goDownInWater()V"))
	public void gensokyolegacy$lavaSwim$sink(LocalPlayer instance, Operation<Void> original) {
		if (LavaSwimHelper.swimsInLava(instance)) {
			LavaSwimHelper.sinkInLava(instance);
		} else {
			original.call(instance);
		}
	}

	/**
	 * A body left behind keeps saying where it is. Vanilla stops the movement packets once the
	 * camera is not the player, and the server then holds its copy of the body still while the
	 * client's own copy falls and is knocked about, so the two drift apart into two places.
	 */
	@WrapOperation(method = "sendPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isControlledCamera()Z"))
	public boolean gensokyolegacy$possessed$bodyStillReports(LocalPlayer instance, Operation<Boolean> original) {
		return original.call(instance) || HeadPossession.isPossessedBody(instance);
	}

}
