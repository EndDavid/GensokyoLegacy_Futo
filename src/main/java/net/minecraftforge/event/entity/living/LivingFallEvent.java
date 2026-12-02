package net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;

/** Fired when a living entity falls; cancel to negate fall damage. */
public class LivingFallEvent extends LivingEvent {

	private final float distance;

	public LivingFallEvent(LivingEntity entity, float distance) {
		super(entity);
		this.distance = distance;
	}

	public float getDistance() {
		return distance;
	}

}
