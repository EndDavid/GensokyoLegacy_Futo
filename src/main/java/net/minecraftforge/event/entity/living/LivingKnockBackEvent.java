package net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;

/** Fired when knockback is applied to a living entity; ratios are the raw directed components. */
public class LivingKnockBackEvent extends LivingEvent {

	private final double ratioX;
	private final double ratioZ;
	private double strength;

	public LivingKnockBackEvent(LivingEntity entity, double ratioX, double ratioZ, double strength) {
		super(entity);
		this.ratioX = ratioX;
		this.ratioZ = ratioZ;
		this.strength = strength;
	}

	public double getRatioX() {
		return ratioX;
	}

	public double getRatioZ() {
		return ratioZ;
	}

	public double getStrength() {
		return strength;
	}

	public void setStrength(double strength) {
		this.strength = strength;
	}

}
