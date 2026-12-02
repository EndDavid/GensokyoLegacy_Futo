package dev.xkmc.l2damagetracker.init;

import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.xkmc.l2damagetracker.contents.attributes.WrappedAttribute;
import dev.xkmc.l2library.base.L2Registrate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The damage tracker's attributes: crit rate/damage, per-source damage scaling, absorption and
 * reduction. The mod's whole damage pipeline reads these.
 *
 * <p>Upstream this class also owned config, packet handler, datagen and Arsenal/Irons compat.
 * This port keeps the attributes (runtime) and drops the rest: config lives in the mod's own
 * config screen, datagen is not part of the port, and the optional mods have no Fabric build
 * (see {@code docs/04-compat-registry.md}).
 */
public final class L2DamageTracker {

	public static final String MODID = "l2damagetracker";
	public static final Logger LOGGER = LogManager.getLogger();

	public static final L2Registrate REGISTRATE = new L2Registrate(MODID);

	public static final TagKey<Attribute> PERCENTAGE = key("percentage");
	public static final TagKey<Attribute> NEGATIVE = key("negative");

	public static final RegistryEntry<WrappedAttribute> CRIT_RATE =
			regWrapped("crit_rate", 0, 0, 1, "Weapon Crit Rate", PERCENTAGE);
	public static final RegistryEntry<WrappedAttribute> CRIT_DMG =
			regWrapped("crit_damage", 0.5, 0, 1000, "Weapon Crit Damage", PERCENTAGE);
	public static final RegistryEntry<WrappedAttribute> BOW_STRENGTH =
			regWrapped("bow_strength", 1, 0, 1000, "Projectile Strength", PERCENTAGE);
	public static final RegistryEntry<WrappedAttribute> EXPLOSION_FACTOR =
			regWrapped("explosion_damage", 1, 0, 1000, "Explosion Damage", PERCENTAGE);
	public static final RegistryEntry<WrappedAttribute> FIRE_FACTOR =
			regWrapped("fire_damage", 1, 0, 1000, "Fire Damage", PERCENTAGE);
	public static final RegistryEntry<WrappedAttribute> MAGIC_FACTOR =
			regWrapped("magic_damage", 1, 0, 1000, "Magic Damage", PERCENTAGE);
	public static final RegistryEntry<WrappedAttribute> ABSORB =
			regWrapped("damage_absorption", 0, 0, 10000, "Damage Absorption");
	public static final RegistryEntry<WrappedAttribute> REDUCTION =
			regWrapped("damage_reduction", 1, -10000, 10000, "Damage after Reduction", PERCENTAGE, NEGATIVE);

	private L2DamageTracker() {
	}

	@SafeVarargs
	public static RegistryEntry<WrappedAttribute> regWrapped(String id, double def, double min, double max,
															 String name, TagKey<Attribute>... keys) {
		REGISTRATE.addRawLang("attribute." + MODID + "." + id, name);
		return REGISTRATE.generic(REGISTRATE, id, ForgeRegistries.ATTRIBUTES.getRegistryKey(),
						() -> new WrappedAttribute("attribute." + MODID + "." + id, def, min, max).setSyncable(true))
				.register();
	}

	public static TagKey<Attribute> key(String id) {
		return TagKey.create(Registries.ATTRIBUTE, new ResourceLocation(MODID, id));
	}

}
