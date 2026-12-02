package net.minecraftforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;

/** Fired when a shield blocks a hit; cancelling lets the damage through. */
@Cancelable
public class ShieldBlockEvent extends LivingEvent {

	private final DamageSource source;
	private final float blocked;

	public ShieldBlockEvent(LivingEntity entity, DamageSource source, float blocked) {
		super(entity);
		this.source = source;
		this.blocked = blocked;
	}

	public DamageSource getDamageSource() {
		return source;
	}

	public float getBlockedDamage() {
		return blocked;
	}

}
