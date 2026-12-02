package net.minecraftforge.fml.loading;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

/** Forge's well-known directories. Fabric exposes the same two roots. */
public enum FMLPaths {

	GAMEDIR(FabricLoader.getInstance().getGameDir()),
	CONFIGDIR(FabricLoader.getInstance().getConfigDir());

	private final Path path;

	FMLPaths(Path path) {
		this.path = path;
	}

	public Path get() {
		return path;
	}

}
