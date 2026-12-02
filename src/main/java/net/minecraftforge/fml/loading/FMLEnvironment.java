package net.minecraftforge.fml.loading;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraftforge.api.distmarker.Dist;

/**
 * Forge exposes the physical side through {@code FMLEnvironment.dist} at class-init time;
 * Fabric answers the same question through {@link FabricLoader#getEnvironmentType()}.
 */
public final class FMLEnvironment {

		/** Forge exposed the active mapping set here; Fabric always runs on named/intermediary. */
	public static final String naming = FabricLoader.getInstance().isDevelopmentEnvironment()
			? "mojang" : "intermediary";

	public static final Dist dist = FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT
			? Dist.CLIENT : Dist.DEDICATED_SERVER;

	private FMLEnvironment() {
	}

}
