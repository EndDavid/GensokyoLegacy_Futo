package dev.xkmc.gensokyolegacy.client.model;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Baked form of a replaced {@code forge:separate_transforms} model.
 *
 * <p>Everything that is not context-dependent delegates to the baked base model, mirroring Forge's
 * {@code SeparateTransformsModel.Baked}; {@link #perspective(ItemDisplayContext)} is called from
 * {@code ItemRenderer} so the display transform of the selected model is the one that gets applied.
 */
public final class SeparateTransformsBaked implements BakedModel {

	private final BakedModel base;
	private final Map<ItemDisplayContext, BakedModel> perspectives;
	private final ItemOverrides overrides;
	private final boolean ambientOcclusion;
	private final boolean blockLight;

	public SeparateTransformsBaked(BakedModel base, Map<ItemDisplayContext, BakedModel> perspectives,
								   ItemOverrides overrides, boolean ambientOcclusion, boolean blockLight) {
		this.base = base;
		this.perspectives = perspectives;
		this.overrides = overrides;
		this.ambientOcclusion = ambientOcclusion;
		this.blockLight = blockLight;
	}

	/** The model to draw for this display context; falls back to the base model like Forge did. */
	public BakedModel perspective(ItemDisplayContext ctx) {
		return perspectives.getOrDefault(ctx, base);
	}

	public boolean has(ItemDisplayContext ctx) {
		return perspectives.containsKey(ctx);
	}

	public BakedModel base() {
		return base;
	}

	@Override
	public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
		return base.getQuads(state, side, rand);
	}

	@Override
	public boolean useAmbientOcclusion() {
		return ambientOcclusion;
	}

	@Override
	public boolean isGui3d() {
		// Forge's SeparateTransformsModel.Baked took this from the wrapper geometry context, whose
		// default is false; the GUI perspective model is a flat item icon anyway.
		return false;
	}

	@Override
	public boolean usesBlockLight() {
		return blockLight;
	}

	@Override
	public boolean isCustomRenderer() {
		return false;
	}

	@Override
	public TextureAtlasSprite getParticleIcon() {
		return base.getParticleIcon();
	}

	@Override
	public ItemTransforms getTransforms() {
		return base.getTransforms();
	}

	@Override
	public ItemOverrides getOverrides() {
		return overrides;
	}

}
