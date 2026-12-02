package net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;

/** Base for events carrying a living entity. */
public class LivingEvent extends Event {

	public final LivingEntity entity;

	public LivingEvent(LivingEntity entity) {
		this.entity = entity;
	}

	public LivingEntity getEntity() {
		return entity;
	}

	public static class LivingTickEvent extends LivingEvent {

		public LivingTickEvent(LivingEntity entity) {
			super(entity);
		}

	}


	/** Fired when a living entity jumps. */
	public static class LivingJumpEvent extends LivingEvent {

		public LivingJumpEvent(net.minecraft.world.entity.LivingEntity entity) {
			super(entity);
		}

	}
	/** Fired when a mob evaluates whether it can see a living entity; multiply the visibility modifier. */
	public static class LivingVisibilityEvent extends LivingEvent {

		private final LivingEntity lookingEntity;
		private double visibilityModifier;

		public LivingVisibilityEvent(LivingEntity entity, LivingEntity lookingEntity, double visibilityModifier) {
			super(entity);
			this.lookingEntity = lookingEntity;
			this.visibilityModifier = visibilityModifier;
		}

		/** The entity doing the looking (the mob whose sight is being tested). */
		public LivingEntity getLookingEntity() {
			return lookingEntity;
		}

		public double getVisibilityModifier() {
			return visibilityModifier;
		}

		public void modifyVisibility(double modifier) {
			visibilityModifier *= modifier;
		}

	}

}
