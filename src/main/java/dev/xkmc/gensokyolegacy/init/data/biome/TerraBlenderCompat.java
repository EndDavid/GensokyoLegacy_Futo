package dev.xkmc.gensokyolegacy.init.data.biome;

import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import terrablender.api.Regions;

/**
 * The only place this mod touches TerraBlender.
 *
 * <p>Isolating it keeps the dependency optional: without TerraBlender the overworld region is simply
 * not registered (the Gensokyo dimension is separate and unaffected), instead of failing to load
 * this class and taking the game down with a {@code NoClassDefFoundError}.
 */
public final class TerraBlenderCompat {

	private TerraBlenderCompat() {
	}

	public static void registerRegions() {
		Regions.register(new GLOverworldRegion(GLModConfig.COMMON.regionWeight.get()));
	}

}
