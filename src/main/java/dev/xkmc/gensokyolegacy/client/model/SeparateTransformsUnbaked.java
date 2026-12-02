package dev.xkmc.gensokyolegacy.client.model;

import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemModelGenerator;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Unbaked form of a replaced {@code forge:separate_transforms} item model: the base model plus the
 * per-{@link ItemDisplayContext} models, all kept as vanilla {@link BlockModel}s.
 *
 * <p>Baking the children through {@link BlockModel#bake(ModelBaker, BlockModel, Function,
 * ModelState, ResourceLocation, boolean)} is what keeps this loader within the vanilla model
 * pipeline: no custom quad generation, no custom texture handling, only model selection.
 */
public final class SeparateTransformsUnbaked implements UnbakedModel {

	private final BlockModel base;
	private final Map<ItemDisplayContext, BlockModel> perspectives;
	private final BlockModel overrides;
	private final boolean ambientOcclusion;
	private final boolean blockLight;

	public SeparateTransformsUnbaked(BlockModel base, Map<ItemDisplayContext, BlockModel> perspectives,
									 BlockModel overrides, boolean ambientOcclusion, boolean blockLight) {
		this.base = base;
		this.perspectives = perspectives;
		this.overrides = overrides;
		this.ambientOcclusion = ambientOcclusion;
		this.blockLight = blockLight;
	}

	@Override
	public Collection<ResourceLocation> getDependencies() {
		Set<ResourceLocation> ids = new LinkedHashSet<>(base.getDependencies());
		perspectives.values().forEach(model -> ids.addAll(model.getDependencies()));
		if (overrides != null) ids.addAll(overrides.getDependencies());
		return ids;
	}

	@Override
	public void resolveParents(Function<ResourceLocation, UnbakedModel> resolver) {
		base.resolveParents(resolver);
		perspectives.values().forEach(model -> model.resolveParents(resolver));
		if (overrides != null) overrides.resolveParents(resolver);
	}

	@Override
	public BakedModel bake(ModelBaker baker,
						   Function<Material, TextureAtlasSprite> spriteGetter,
						   ModelState state, ResourceLocation modelId) {
		// Forge baked both base and perspectives with the wrapper JSON's gui_light, so the last
		// argument (side-lit) is the wrapper's setting, not each child's.
		BakedModel bakedBase = bakeChild(baker, base, spriteGetter, state, modelId, blockLight);
		Map<ItemDisplayContext, BakedModel> bakedPerspectives = new EnumMap<>(ItemDisplayContext.class);
		perspectives.forEach((ctx, model) ->
				bakedPerspectives.put(ctx, bakeChild(baker, model, spriteGetter, state, modelId, blockLight)));

		ItemOverrides bakedOverrides = overrides == null
				? ItemOverrides.EMPTY
				: overrides.getItemOverrides(baker, overrides);
		return new SeparateTransformsBaked(bakedBase, bakedPerspectives, bakedOverrides,
				ambientOcclusion, blockLight);
	}


	/**
	 * Bakes one child model the way {@code ModelBakery} would have baked it as a top-level model.
	 *
	 * <p>The perspective models are inline JSON copied from upstream, so most of them are
	 * {@code minecraft:item/generated} children: that geometry does not exist in the JSON, the
	 * vanilla item-model generator synthesizes it from the texture. Baking such a model directly
	 * would produce zero quads (an invisible icon), so the generation step is replayed here.
	 */
	private static BakedModel bakeChild(ModelBaker baker, BlockModel model,
										Function<Material, TextureAtlasSprite> spriteGetter,
										ModelState state, ResourceLocation modelId, boolean blockLight) {
		BlockModel toBake = model;
		if (model.getRootModel() == ModelBakery.GENERATION_MARKER) {
			toBake = new ItemModelGenerator().generateBlockModel(spriteGetter, model);
		}
		return toBake.bake(baker, toBake, spriteGetter, state, modelId, blockLight);
	}

}
