package dev.xkmc.l2library.util;

import dev.xkmc.l2library.client.ClientProxy;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.server.ServerHolder;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * Side-safe entry point to the current player / world.
 *
 * <p>Client-typed accessors live in {@link ClientProxy}; here they are reached only through nested
 * {@link DistExecutor} suppliers, so {@code ClientProxy} (and the vanilla client classes it names)
 * are resolved on the client and never loaded by a dedicated server. That matters on Fabric, which
 * does not strip client-only members from common classes (see ADR 0001).
 */
public class Proxy {

	@Nullable
	public static Player getPlayer() {
		return DistExecutor.unsafeRunForDist(() -> ClientProxy::getPlayer, () -> () -> null);
	}

	@Nullable
	public static Level getWorld() {
		return DistExecutor.unsafeRunForDist(() -> ClientProxy::getWorld, () -> () -> null);
	}

	@Nullable
	public static Player getPlayerByUUID(UUID id) {
		return DistExecutor.unsafeRunForDist(() -> () -> ClientProxy.getPlayerByUUID(id), () -> () -> null);
	}

	public static Optional<MinecraftServer> getServer() {
		return Optional.ofNullable(ServerHolder.get());
	}

}
