package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * Fired when a player's attack would crit, letting mods scale or suppress the multiplier.
 */
@Cancelable
public class CriticalHitEvent extends PlayerEvent {

	private final Entity target;
	private final float originalDamage;
	private final boolean vanillaCritical;
	private float damageMultiplier;

	public CriticalHitEvent(Player player, Entity target, float originalDamage, boolean vanillaCritical,
							float damageMultiplier) {
		super(player);
		this.target = target;
		this.originalDamage = originalDamage;
		this.vanillaCritical = vanillaCritical;
		this.damageMultiplier = damageMultiplier;
	}

	public Entity getTarget() {
		return target;
	}

	public float getOriginalDamage() {
		return originalDamage;
	}

	public boolean isVanillaCritical() {
		return vanillaCritical;
	}

	public float getDamageMultiplier() {
		return damageMultiplier;
	}

	public void setDamageMultiplier(float damageMultiplier) {
		this.damageMultiplier = damageMultiplier;
	}

	/** Forge's older name for the same value. */
	public float getDamageModifier() {
		return damageMultiplier;
	}

	public void setDamageModifier(float damageMultiplier) {
		this.damageMultiplier = damageMultiplier;
	}

}
