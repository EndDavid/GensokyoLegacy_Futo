package net.minecraftforge.event.entity.living;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * Mob-effect lifecycle events. Forge posted these from {@code LivingEntity}'s effect handling;
 * the port bridges them there.
 */
public class MobEffectEvent extends LivingEvent {

	protected final MobEffectInstance effect;

	public MobEffectEvent(LivingEntity entity, MobEffectInstance effect) {
		super(entity);
		this.effect = effect;
	}

	public MobEffectInstance getEffectInstance() {
		return effect;
	}

	public MobEffect getEffect() {
		return effect.getEffect();
	}

	/** Fired when an effect is about to be applied; cancelling prevents it. */
	@Cancelable
	public static class Applicable extends MobEffectEvent {

		public Applicable(LivingEntity entity, MobEffectInstance effect) {
			super(entity, effect);
		}

	}

	public static class Added extends MobEffectEvent {

		private final MobEffectInstance oldEffect;
		private final net.minecraft.world.entity.Entity source;

		public Added(LivingEntity entity, MobEffectInstance oldEffect, MobEffectInstance effect,
					 net.minecraft.world.entity.Entity source) {
			super(entity, effect);
			this.oldEffect = oldEffect;
			this.source = source;
		}

		/** The instance that was replaced, or null when the effect is new. */
		@javax.annotation.Nullable
		public MobEffectInstance getOldEffect() {
			return oldEffect;
		}

		/** Whoever applied the effect, when the caller knows. */
		@javax.annotation.Nullable
		public net.minecraft.world.entity.Entity getEffectSource() {
			return source;
		}

	}

	public static class Remove extends MobEffectEvent {

		private final net.minecraft.world.effect.MobEffectInstance removing;

		public Remove(LivingEntity entity, MobEffect effect,
					  @javax.annotation.Nullable net.minecraft.world.effect.MobEffectInstance removing) {
			super(entity, new MobEffectInstance(effect));
			this.removing = removing;
		}

		public MobEffectInstance getRemovingEffect() {
			return removing;
		}

	}

	/** Fired when an effect expires naturally. */
	public static class Expired extends MobEffectEvent {

		public Expired(LivingEntity entity, MobEffectInstance effect) {
			super(entity, effect);
		}

	}

}
