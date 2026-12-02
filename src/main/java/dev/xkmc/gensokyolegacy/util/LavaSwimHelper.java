package dev.xkmc.gensokyolegacy.util;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.ForgeMod;

/**
 * Behaviour-level port of Forge's {@code canSwimInFluidType(LAVA_TYPE)} semantics.
 *
 * <p>Forge patches the swim state machine ({@code Entity#updateSwimming},
 * {@code Entity#isVisuallyCrawling}) and the client sprint/sink decision points in
 * {@code LocalPlayer#aiStep} to treat any fluid whose {@code FluidType} allows swimming as
 * "water-like". The port has no generic Forge fluid-height system, so this helper centralises the
 * only case the upstream mod cares about: lava, when the entity has
 * {@code GLEffects.LAVA_AFFINITY} or {@code MobEffects.FIRE_RESISTANCE}
 * ({@link LavaEffectsHelper#canLavaSwim}).
 *
 * <p>Everything here is a no-op unless the entity is actually inside lava (plus the effect), so
 * entities without the effect keep exactly the vanilla behaviour.
 */
public final class LavaSwimHelper {

	private LavaSwimHelper() {
	}

	/** Forge {@code canSwimInFluidType(ForgeMod.LAVA_TYPE)} after the upstream wrapper. */
	public static boolean canLavaSwim(LivingEntity le) {
		return LavaEffectsHelper.canLavaSwim(le);
	}

	/**
	 * Lava analogue of Forge's {@code isInWater() || isInFluidType(ft -> canSwimInFluidType(ft))}
	 * checks: inside lava and allowed to swim there.
	 */
	public static boolean swimsInLava(LivingEntity le) {
		return le.isInLava() && canLavaSwim(le);
	}

	/**
	 * Forge {@code IForgeEntity#canStartSwimming()}: the eye is inside a fluid the entity can swim
	 * in. Water is already handled by vanilla's {@code isUnderWater()}, so only lava is modelled.
	 */
	public static boolean canStartSwimmingInLava(LivingEntity le) {
		return le.isInLava() && le.isEyeInFluid(FluidTags.LAVA) && canLavaSwim(le);
	}

	/** Forge {@code jumpInFluid(ForgeMod.LAVA_TYPE)}: {@code 0.04 * SWIM_SPEED}, doubled by LAVA_AFFINITY. */
	public static void jumpInLava(LivingEntity le) {
		le.setDeltaMovement(le.getDeltaMovement().add(0, swimImpulse(le), 0));
	}

	/** Forge {@code sinkInFluid(ForgeMod.LAVA_TYPE)}: {@code -0.04 * SWIM_SPEED}, doubled by LAVA_AFFINITY. */
	public static void sinkInLava(LivingEntity le) {
		le.setDeltaMovement(le.getDeltaMovement().add(0, -swimImpulse(le), 0));
	}

	/**
	 * Forge's fluid impulse: {@code 0.04F * SWIM_SPEED}, then the upstream lava multiplier
	 * ({@link LavaEffectsHelper#lavaSwim} doubles it only for LAVA_AFFINITY; fire resistance keeps
	 * the normal speed).
	 */
	private static double swimImpulse(LivingEntity le) {
		double y = 0.04F * le.getAttributeValue(ForgeMod.SWIM_SPEED.value());
		return LavaEffectsHelper.lavaSwim(le, y);
	}

}
