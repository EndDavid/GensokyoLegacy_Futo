package net.minecraftforge.fml;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Forge's logical side. Datagen runs in its own "data" mode on Forge; we never run it,
 * so the two runtime sides are all this enum needs.
 */
public enum LogicalSide {

	CLIENT,
	SERVER;

	public static LogicalSide from(Dist dist) {
		return dist == Dist.CLIENT ? CLIENT : SERVER;
	}

	public boolean isClient() {
		return this == CLIENT;
	}

	public boolean isServer() {
		return this == SERVER;
	}

	/** The side this process is running on. */
	public static LogicalSide current() {
		return from(FMLEnvironment.dist);
	}

}
