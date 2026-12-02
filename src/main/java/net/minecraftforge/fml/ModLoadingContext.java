package net.minecraftforge.fml;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Forge's config registration entry point.
 *
 * <p>On Fabric the config system itself comes from ForgeConfigAPIPort, which replaced
 * {@code ModLoadingContext.registerConfig} with {@code ForgeConfigRegistry}. This class keeps the
 * old call shape by forwarding, and reports the "active container" as the mod whose id was set
 * at bootstrap (Forge derived it from the calling mod's class).
 */
public final class ModLoadingContext {

	private static final ModLoadingContext INSTANCE = new ModLoadingContext();
	private static String activeModId = "gensokyolegacy";

	private ModLoadingContext() {
	}

	public static ModLoadingContext get() {
		return INSTANCE;
	}

	/** Set once by the mod bootstrap; Forge derived this from the caller's mod file. */
	public static void setActiveModId(String modId) {
		activeModId = modId;
	}

	public ModContainer getActiveContainer() {
		return new ModContainer(activeModId);
	}

	/** Forge derived the file name from the mod id and config type. */
	public void registerConfig(ModConfig.Type type, IConfigSpec spec) {
		registerConfig(type, spec, defaultFileName(type));
	}

	public static String defaultFileName(ModConfig.Type type) {
		return activeModId + "-" + type.name().toLowerCase(java.util.Locale.ROOT) + ".toml";
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public void registerConfig(ModConfig.Type type, IConfigSpec spec, String fileName) {
		if (spec instanceof net.minecraftforge.common.ForgeConfigSpec forgeSpec) {
			fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry.INSTANCE
					.register(activeModId, type, forgeSpec, fileName);
		}
	}

	/** The subset of Forge's {@code ModContainer} the code reads. */
	public record ModContainer(String modId) {

		public String getModId() {
			return modId;
		}

	}

	/** Compile-time convenience: whether the mod is loaded. */
	public boolean isLoaded(String modId) {
		return FabricLoader.getInstance().isModLoaded(modId);
	}

}
