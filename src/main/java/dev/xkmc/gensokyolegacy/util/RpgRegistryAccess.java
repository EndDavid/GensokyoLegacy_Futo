package dev.xkmc.gensokyolegacy.util;

import net.minecraft.core.RegistryAccess;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.server.ServerHolder;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the registry access of the currently running side, for lazy holders that are decoded before
 * their registry is available (see {@code LazyDialogHolder}).
 *
 * <p>Server side uses the port's {@link ServerHolder}; the client side is reached through
 * {@link DistExecutor} so this common class never names a client-only class.
 */
public final class RpgRegistryAccess {

	private RpgRegistryAccess() {
	}

	@Nullable
	public static RegistryAccess get() {
		var server = ServerHolder.get();
		if (server != null) return server.registryAccess();
		return DistExecutor.unsafeRunForDist(
				() -> () -> dev.xkmc.gensokyolegacy.client.RpgClientRegistryAccess.get(),
				() -> () -> null);
	}

}
