package dev.xkmc.gensokyolegacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Reports items whose model resolved to the missing model.
 *
 * <p>A missing texture and a missing model look the same in game (the purple/black checker), so this
 * prints the ids that actually fall back to {@code missing}, which is what has to be fixed.
 */
public final class ModelAudit {

	private static final Logger LOGGER = LogManager.getLogger("gensokyolegacy");

	private ModelAudit() {
	}

	private static boolean done = false;

	/**
	 * Runs once the main menu exists, which is the first moment the baked model table is populated
	 * ({@code CLIENT_STARTED} is still too early: the registry is null there).
	 */
	public static void schedule() {
		if (!net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) return;
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (done || client.screen == null) return;
			done = true;
			client.execute(ModelAudit::report);
		});
	}

	public static void report() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null) return;
		// Resolving a model here needs a level/entity context, so this only dumps the ids; the
		// comparison against the shipped model files is done offline by port/audit-models.py.
		List<String> ids = new ArrayList<>();
		for (Item item : BuiltInRegistries.ITEM) {
			ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
			if (id.getNamespace().equals("gensokyolegacy")) ids.add(id.getPath());
		}
		probe(minecraft, ids);

		java.util.Collections.sort(ids);
		LOGGER.info("item ids ({}): {}", ids.size(), ids);

		// How many of them actually reach each tab: a tab that only got a fraction of the items
		// means the tab-filling path is broken, which looks like "missing content" in game.
		for (var entry : BuiltInRegistries.CREATIVE_MODE_TAB.entrySet()) {
			ResourceLocation tabId = entry.getKey().location();
			if (!tabId.getNamespace().equals("gensokyolegacy")) continue;
			int count = 0;
			for (ItemStack stack : entry.getValue().getDisplayItems()) {
				if (BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("gensokyolegacy"))
					count++;
			}
			LOGGER.info("tab {} -> {} mod items", tabId, count);
		}
	}


	/** Dumps the baked model of a few problem items: class, quad count, transforms. */
	private static void probe(Minecraft minecraft, List<String> ids) {
		String[] sample = {"ibuki_gourd", "doll_glove", "iron_dagger", "suwako_hat", "koishi_hat"};
		for (String name : sample) {
			try {
				var loc = new net.minecraft.client.resources.model.ModelResourceLocation(
						new ResourceLocation("gensokyolegacy", name), "inventory");
				BakedModel model = minecraft.getModelManager().getModel(loc);
				int quads = model == null ? -1 : model.getQuads(null,
						net.minecraft.core.Direction.NORTH, net.minecraft.util.RandomSource.create(0)).size();
				LOGGER.info("probe {} -> {} quads={} gui3d={}", name,
						model == null ? "null" : model.getClass().getSimpleName(), quads,
						model != null && model.isGui3d());
			} catch (Throwable t) {
				LOGGER.info("probe {} -> {}", name, t.toString());
			}
		}
	}

}
