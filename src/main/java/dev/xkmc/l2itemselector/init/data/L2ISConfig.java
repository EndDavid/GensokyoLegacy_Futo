package dev.xkmc.l2itemselector.init.data;
import dev.xkmc.l2itemselector.init.L2ItemSelector;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import org.apache.commons.lang3.tuple.Pair;

public class L2ISConfig {

	public static class Client {

		public final ForgeConfigSpec.BooleanValue useFastSwitchWheel;

		Client(ForgeConfigSpec.Builder builder) {
			useFastSwitchWheel = builder
					.comment("Use alternative wheel that click wheel key switches item")
					.define("useFastSwitchWheel", false);
		}

	}

	public static class Common {

		Common(ForgeConfigSpec.Builder builder) {
		}

	}

	public static final ForgeConfigSpec CLIENT_SPEC;
	public static final Client CLIENT;

	public static final ForgeConfigSpec COMMON_SPEC;
	public static final Common COMMON;

	static {
		final Pair<Client, ForgeConfigSpec> client = new ForgeConfigSpec.Builder().configure(Client::new);
		CLIENT_SPEC = client.getRight();
		CLIENT = client.getLeft();

		final Pair<Common, ForgeConfigSpec> common = new ForgeConfigSpec.Builder().configure(Common::new);
		COMMON_SPEC = common.getRight();
		COMMON = common.getLeft();
	}

	/**
	 * Registers any relevant listeners for config
	 */
	public static void init() {
		register(ModConfig.Type.CLIENT, CLIENT_SPEC);
		register(ModConfig.Type.COMMON, COMMON_SPEC);
	}

	private static void register(ModConfig.Type type, IConfigSpec<?> spec) {
		// The libraries are merged into one jar here, so the active container would name every
		// config after this mod; each library keeps its own file instead.
		String path = "l2_configs/" + L2ItemSelector.MODID + "-" + type.extension() + ".toml";
		ModLoadingContext.get().registerConfig(type, spec, path);
	}


}
