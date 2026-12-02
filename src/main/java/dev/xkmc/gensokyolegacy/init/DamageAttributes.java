package dev.xkmc.gensokyolegacy.init;

import dev.xkmc.gensokyolegacy.mixin.AttributeMapAccessor;
import dev.xkmc.l2damagetracker.init.L2DamageTracker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;

import java.util.List;

/**
 * Gives a living entity the l2damagetracker attributes.
 *
 * <p>Forge added them with {@code EntityAttributeModificationEvent}. That cannot be reproduced from
 * {@code createLivingAttributes}: the attribute supplier is built during bootstrap, long before this
 * mod's registry entries exist. Inserting into the entity's own attribute map when the entity loads
 * runs late enough, and covers every entity type the event covered.
 */
public final class DamageAttributes {

	private DamageAttributes() {
	}

	public static void apply(LivingEntity entity) {
		if (entity == null) return;
		var map = entity.getAttributes();
		var raw = ((AttributeMapAccessor) map).gensokyolegacy$attributes();
		List<Attribute> attributes;
		try {
			attributes = List.of(
					L2DamageTracker.CRIT_RATE.get(),
					L2DamageTracker.CRIT_DMG.get(),
					L2DamageTracker.BOW_STRENGTH.get(),
					L2DamageTracker.EXPLOSION_FACTOR.get(),
					L2DamageTracker.FIRE_FACTOR.get(),
					L2DamageTracker.MAGIC_FACTOR.get(),
					L2DamageTracker.ABSORB.get(),
					L2DamageTracker.REDUCTION.get());
		} catch (Throwable t) {
			// registries are not up yet; the next entity load will try again
			return;
		}
		for (Attribute attribute : attributes) {
			if (attribute == null || raw.containsKey(attribute)) continue;
			raw.put(attribute, new AttributeInstance(attribute, instance -> {
			}));
		}
	}

}
