package dev.xkmc.l2damagetracker.init.data;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;

/**
 * Damage-type tags shared by the L2 libraries.
 *
 * <p>Upstream this class extends {@code DamageTypeAndTagsGen} (a datagen provider) and pulls in
 * optional Ars Nouveau / Iron's Spellbooks tags. This port keeps only the tag constants that
 * runtime code references — datagen is not part of this port, and those optional mods have no
 * Fabric build (see {@code docs/04-compat-registry.md}).
 */
public final class L2DamageTypes {

	public static final TagKey<DamageType> MATERIAL_MUX = tag("l2damagetracker", "material_mux");
	public static final TagKey<DamageType> MAGIC = tag("forge", "is_magic");
	public static final TagKey<DamageType> BYPASS_MAGIC = tag("l2damagetracker", "bypass_magic");
	public static final TagKey<DamageType> DIRECT = tag("l2damagetracker", "direct");

	private L2DamageTypes() {
	}

	private static TagKey<DamageType> tag(String namespace, String path) {
		return TagKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(namespace, path));
	}

}
