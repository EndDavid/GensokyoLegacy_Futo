package dev.xkmc.gensokyolegacy.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.fabricators_of_create.porting_lib.models.util.RenderTypeUtil;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.BufferedReader;
import java.io.IOException;

/**
 * Registers each block's render layer from the {@code render_type} its model declares.
 *
 * <p>Forge read {@code render_type} while baking the model. Fabric's chunk renderer instead asks
 * {@link BlockRenderLayerMap} which layer a block belongs to, and a block that is missing there is
 * drawn solid — which is why every cross plant (broom grass, bracken, …) showed as opaque quads
 * instead of leaving its transparent pixels alone.
 *
 * <p>Resolving it from the JSON rather than hard-coding a list keeps new blocks correct without
 * editing code: the model says cutout, the block gets cutout.
 */
public final class BlockRenderTypeBridge {

	private BlockRenderTypeBridge() {
	}

	public static void register() {
		var manager = Minecraft.getInstance().getResourceManager();
		int count = 0;
		for (var block : BuiltInRegistries.BLOCK) {
			var id = BuiltInRegistries.BLOCK.getKey(block);
			if (!owns(id)) continue;
			RenderType type = resolve(manager, id);
			if (type == null) continue;
			BlockRenderLayerMap.INSTANCE.putBlock(block, type);
			count++;
		}
		org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
				.info("Registered {} block render layers from render_type", count);
	}

	private static boolean owns(ResourceLocation id) {
		return id.getNamespace().equals("gensokyolegacy")
				|| id.getNamespace().equals("danmaku_api")
				|| id.getNamespace().equals("l2modularblock");
	}

	private static RenderType resolve(net.minecraft.server.packs.resources.ResourceManager manager,
									  ResourceLocation block) {
		try {
			var state = read(manager, new ResourceLocation(block.getNamespace(),
					"blockstates/" + block.getPath() + ".json"));
			if (state == null) return null;
			String model = modelOf(state);
			if (model == null) return null;
			for (int depth = 0; depth < 8 && model != null; depth++) {
				var loc = new ResourceLocation(model);
				var json = read(manager, new ResourceLocation(loc.getNamespace(),
						"models/" + loc.getPath() + ".json"));
				if (json == null) return null;
				if (json.has("render_type")) {
					return RenderTypeUtil.get(new ResourceLocation(json.get("render_type").getAsString()));
				}
				model = json.has("parent") ? json.get("parent").getAsString() : null;
			}
		} catch (Throwable ignored) {
			// a broken model is the model loader's problem, not this bridge's
		}
		return null;
	}

	private static String modelOf(JsonObject state) {
		if (state.has("variants")) {
			var variants = state.getAsJsonObject("variants");
			for (var key : variants.keySet()) {
				var entry = variants.get(key);
				// Weighted variants (flowers, mushrooms, grass) are JSON arrays, not objects.
				// Missing this case left those blocks unregistered, so their transparent pixels
				// were drawn in the solid layer as opaque quads.
				if (entry.isJsonArray()) {
					for (var candidate : entry.getAsJsonArray()) {
						if (!candidate.isJsonObject()) continue;
						var model = candidate.getAsJsonObject().get("model");
						if (model != null && model.isJsonPrimitive())
							return model.getAsString();
					}
				}
				if (entry.isJsonObject() && entry.getAsJsonObject().has("model")) {
					return entry.getAsJsonObject().get("model").getAsString();
				}
			}
		}
		if (state.has("multipart")) {
			for (var part : state.getAsJsonArray("multipart")) {
				if (!part.isJsonObject()) continue;
				var apply = part.getAsJsonObject().get("apply");
				if (apply == null) continue;
				if (apply.isJsonArray() && !apply.getAsJsonArray().isEmpty()) {
					return apply.getAsJsonArray().get(0).getAsJsonObject().get("model").getAsString();
				}
				if (apply.isJsonObject() && apply.getAsJsonObject().has("model")) {
					return apply.getAsJsonObject().get("model").getAsString();
				}
			}
		}
		return null;
	}

	private static JsonObject read(net.minecraft.server.packs.resources.ResourceManager manager,
								   ResourceLocation id) throws IOException {
		Resource resource = manager.getResource(id).orElse(null);
		if (resource == null) return null;
		try (BufferedReader reader = resource.openAsReader()) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

}
