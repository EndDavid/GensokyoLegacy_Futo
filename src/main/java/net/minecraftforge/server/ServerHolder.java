package net.minecraftforge.server;

import net.minecraft.server.MinecraftServer;

import javax.annotation.Nullable;

/**
 * Holds the running server. Forge exposed {@code ServerLifecycleHooks.getCurrentServer()}; the
 * value is set and cleared by the lifecycle bridge on {@code ServerLifecycleEvents}.
 */
public final class ServerHolder {

	@Nullable
	private static volatile MinecraftServer server;

	private ServerHolder() {
	}

	@Nullable
	public static MinecraftServer get() {
		return server;
	}

	public static void set(@Nullable MinecraftServer value) {
		server = value;
	}

}
