package dev.xkmc.l2library.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Client-only accessors used by {@link dev.xkmc.l2library.util.Proxy}.
 *
 * <p>They live in a separate class so the common {@code Proxy} never names a client type in a
 * signature or a method body: Fabric does not strip {@code @OnlyIn(CLIENT)} members, and a common
 * class that mentions {@code LocalPlayer} fails to load on a dedicated server (ADR 0001).
 */
public final class ClientProxy {

	private ClientProxy() {
	}

	@Nullable
	public static LocalPlayer getPlayer() {
		return Minecraft.getInstance().player;
	}

	@Nullable
	public static ClientLevel getWorld() {
		return Minecraft.getInstance().level;
	}

	@Nullable
	public static Player getPlayerByUUID(UUID id) {
		ClientLevel level = Minecraft.getInstance().level;
		return level == null ? null : level.getPlayerByUUID(id);
	}

}
