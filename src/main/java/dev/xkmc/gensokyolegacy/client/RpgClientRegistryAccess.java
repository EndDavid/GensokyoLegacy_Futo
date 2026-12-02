package dev.xkmc.gensokyolegacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import org.jetbrains.annotations.Nullable;

/**
 * Client half of {@link dev.xkmc.gensokyolegacy.util.RpgRegistryAccess}: lazy datapack-registry
 * holders resolve against the client level's synced registries.
 */
public final class RpgClientRegistryAccess {

	private RpgClientRegistryAccess() {
	}

	@Nullable
	public static RegistryAccess get() {
		var level = Minecraft.getInstance().level;
		return level == null ? null : level.registryAccess();
	}

}
