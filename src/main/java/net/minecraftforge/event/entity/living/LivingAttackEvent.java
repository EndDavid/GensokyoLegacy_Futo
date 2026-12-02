package net.minecraftforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * Fired before a living entity takes damage; cancelling it drops the hit.
 * Forge posted these from patched {@code LivingEntity#hurt}; the port bridges them there.
 */
@Cancelable
public class LivingAttackEvent extends LivingEvent {

	private final DamageSource source;
	private final float amount;

	public LivingAttackEvent(LivingEntity entity, DamageSource source, float amount) {
		super(entity);
		this.source = source;
		this.amount = amount;
	}

	public DamageSource getSource() {
		return source;
	}

	public float getAmount() {
		return amount;
	}

}
