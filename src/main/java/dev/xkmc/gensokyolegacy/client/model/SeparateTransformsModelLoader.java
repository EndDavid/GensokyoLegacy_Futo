package dev.xkmc.gensokyolegacy.client.model;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin.DataLoader;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemDisplayContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Fabric equivalent of Forge's {@code forge:separate_transforms} model loader.
 *
 * <p>Upstream item models rely on that loader: a {@code base} model plus a {@code perspectives} map
 * that swaps the model per {@link ItemDisplayContext} (a 3D model in the hand, a flat icon in the
 * GUI). Fabric has no such loader, which is why the port flattened those models. This class reads
 * every item model JSON that carries the Forge loader id before model baking starts and returns a
 * {@link SeparateTransformsUnbaked} for exactly those ids; the baked result is a
 * {@link SeparateTransformsBaked} whose perspective is picked inside {@code ItemRenderer}.
 *
 * <p>{@link PreparableModelLoadingPlugin} is used rather than a plain {@link ModelLoadingPlugin}
 * because detecting the loader id needs the model JSONs, i.e. the resource manager.
 */
public final class SeparateTransformsModelLoader implements PreparableModelLoadingPlugin<Map<ResourceLocation, SeparateTransformsUnbaked>> {

	private static final Logger LOGGER = LogManager.getLogger("gensokyolegacy");
	/**
	 * Forge's id stays accepted so unmodified upstream JSON (and third-party packs) still work; the
	 * port's own resources use {@link #PORT_LOADER} instead, which keeps Porting Lib's model-loader
	 * registry from warning about an unknown {@code forge:} loader.
	 */
	private static final String FORGE_LOADER = "forge:separate_transforms";
	private static final String PORT_LOADER = "gensokyolegacy:separate_transforms";
	private static final Gson GSON = new Gson();

	private SeparateTransformsModelLoader() {
	}

	public static void register() {
		DataLoader<Map<ResourceLocation, SeparateTransformsUnbaked>> loader = SeparateTransformsModelLoader::load;
		PreparableModelLoadingPlugin.register(loader, new SeparateTransformsModelLoader());
	}

	@Override
	public void onInitializeModelLoader(Map<ResourceLocation, SeparateTransformsUnbaked> models,
										ModelLoadingPlugin.Context context) {
		LOGGER.info("separate_transforms models: {}", models.size());
		if (models.isEmpty()) return;
		context.resolveModel().register(res -> models.get(res.id()));
	}

	private static CompletableFuture<Map<ResourceLocation, SeparateTransformsUnbaked>> load(
			ResourceManager manager, Executor executor) {
		return CompletableFuture.supplyAsync(() -> {
			Map<ResourceLocation, SeparateTransformsUnbaked> out = new LinkedHashMap<>();
			manager.listResources("models", id -> id.getPath().endsWith(".json"))
					.forEach((id, resource) -> {
						ResourceLocation modelId = modelIdOf(id);
						if (modelId == null) return;
						try {
							SeparateTransformsUnbaked spec = parse(modelId, resource);
							if (spec != null) out.put(modelId, spec);
						} catch (Exception ex) {
							LOGGER.warn("separate_transforms: cannot read {}: {}", id, ex.toString());
						}
					});
			return out;
		}, executor);
	}

	/**
	 * Turns {@code namespace:models/item/foo.json} into {@code namespace:item/foo}, but only for
	 * item models: upstream only uses the loader on items, and skipping block models keeps the
	 * resource scan cheap and the blast radius small.
	 */
	private static ResourceLocation modelIdOf(ResourceLocation resourceId) {
		String path = resourceId.getPath();
		if (!path.startsWith("models/item/") || !path.endsWith(".json")) return null;
		String modelPath = path.substring("models/".length(), path.length() - ".json".length());
		return new ResourceLocation(resourceId.getNamespace(), modelPath);
	}

	private static SeparateTransformsUnbaked parse(ResourceLocation modelId, Resource resource) throws IOException {
		try (Reader reader = resource.openAsReader()) {
			JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
			JsonElement loader = root.get("loader");
			if (loader == null) return null;
			String loaderId = loader.getAsString();
			if (!FORGE_LOADER.equals(loaderId) && !PORT_LOADER.equals(loaderId)) return null;

			BlockModel base = parseModel(root.get("base"));
			if (base == null) {
				LOGGER.warn("separate_transforms: {} has no base model", modelId);
				return null;
			}

			Map<ItemDisplayContext, BlockModel> perspectives = new EnumMap<>(ItemDisplayContext.class);
			JsonElement perspectiveElement = root.get("perspectives");
			if (perspectiveElement != null && perspectiveElement.isJsonObject()) {
				for (Map.Entry<String, JsonElement> e : perspectiveElement.getAsJsonObject().entrySet()) {
					ItemDisplayContext ctx = displayContext(e.getKey());
					if (ctx == null) {
						LOGGER.warn("separate_transforms: {} has unknown perspective {}", modelId, e.getKey());
						continue;
					}
					BlockModel model = parseModel(e.getValue());
					if (model != null) perspectives.put(ctx, model);
				}
			}

			// The wrapper's item overrides live on the separate_transforms JSON itself (not on the
			// base model), so they are parsed from a sanitized copy of the top-level JSON.
			BlockModel overrides = null;
			JsonElement overrideElement = root.get("overrides");
			if (overrideElement != null && overrideElement.isJsonArray()) {
				JsonArray array = overrideElement.getAsJsonArray();
				if (!array.isEmpty()) {
					JsonObject sanitized = new JsonObject();
					sanitized.add("overrides", array);
					overrides = BlockModel.fromString(GSON.toJson(sanitized));
				}
			}

			boolean blockLight = root.has("gui_light")
					&& "side".equals(root.get("gui_light").getAsString().toLowerCase(Locale.ROOT));
			boolean ambientOcclusion = !root.has("ambientocclusion") || root.get("ambientocclusion").getAsBoolean();
			return new SeparateTransformsUnbaked(base, perspectives, overrides, ambientOcclusion, blockLight);
		}
	}

	/**
	 * Accepts both shapes Forge allowed for a child model: an inline model object
	 * ({@code {"parent": ...}}) or a bare model id string.
	 */
	private static BlockModel parseModel(JsonElement element) {
		if (element == null || element.isJsonNull()) return null;
		if (element.isJsonPrimitive()) {
			String id = element.getAsString();
			JsonObject wrapper = new JsonObject();
			wrapper.addProperty("parent", id);
			return BlockModel.fromString(GSON.toJson(wrapper));
		}
		if (!element.isJsonObject()) return null;
		return BlockModel.fromString(GSON.toJson(element));
	}

	private static ItemDisplayContext displayContext(String name) {
		return Arrays.stream(ItemDisplayContext.values())
				.filter(ctx -> ctx.getSerializedName().equals(name))
				.findFirst().orElse(null);
	}

	/** Lower-cased view kept for diagnostics from the harness. */
	public static Set<String> knownLoaderIds() {
		return Set.of(FORGE_LOADER, PORT_LOADER);
	}

}
