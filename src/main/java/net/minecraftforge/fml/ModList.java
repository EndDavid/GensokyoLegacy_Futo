package net.minecraftforge.fml;

import net.fabricmc.loader.api.FabricLoader;

import java.util.List;

/**
 * Forge's loaded-mod list. Fabric answers the same question directly, so only the queries the
 * code uses are forwarded.
 */
public final class ModList {

	private static final ModList INSTANCE = new ModList();

	private ModList() {
	}

	public static ModList get() {
		return INSTANCE;
	}

	public boolean isLoaded(String modId) {
		return FabricLoader.getInstance().isModLoaded(modId);
	}

	public List<String> getModIds() {
		return FabricLoader.getInstance().getAllMods().stream()
				.map(container -> container.getMetadata().getId())
				.toList();
	}

}
