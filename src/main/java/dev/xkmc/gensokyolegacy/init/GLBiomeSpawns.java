package dev.xkmc.gensokyolegacy.init;

import dev.xkmc.gensokyolegacy.init.data.biome.GLBiomeGen;
import dev.xkmc.gensokyolegacy.init.data.biome.biomes.MagicalForestBiomeGen;
import dev.xkmc.gensokyolegacy.init.data.biome.biomes.MyourenTempleBarrensBiomeGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.minecraft.world.entity.MobCategory;

/**
 * Natural mob spawns, the Fabric replacement for the Forge biome modifiers the mod used to generate.
 *
 * <p>Upstream added {@code plain_fairy} to the {@code has_spawn/plain_fairy} biome tag and
 * {@code stray_ghost} to the Myouren temple barrens. Both json pieces exist in this port; only the
 * code that consumes them was missing, so no fairy or ghost ever spawned naturally.
 */
public final class GLBiomeSpawns {

	private GLBiomeSpawns() {
	}

	public static void register() {
		var fairy = GLEntities.PLAIN_FAIRY.get();
		BiomeModifications.addSpawn(
				context -> context.hasTag(GLBiomeGen.PLAIN_FAIRY_SPAWN),
				MobCategory.CREATURE, fairy, 10, 3, 3);

		BiomeModifications.addSpawn(
				context -> context.getBiomeKey().equals(MyourenTempleBarrensBiomeGen.KEY),
				MobCategory.CREATURE, GLEntities.STRAY_GHOST.get(), 10, 1, 1);

		// upstream 1.0.8.3 forge:add_spawns biome modifier: stray dolls in the magical forest
		BiomeModifications.addSpawn(
				context -> context.getBiomeKey().equals(MagicalForestBiomeGen.KEY),
				MobCategory.CREATURE, GLEntities.STRAY_DOLL.get(), 10, 3, 5);
	}

}
