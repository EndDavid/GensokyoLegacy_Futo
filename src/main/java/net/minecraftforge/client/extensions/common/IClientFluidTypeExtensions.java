package net.minecraftforge.client.extensions.common;

import io.github.fabricators_of_create.porting_lib.fluids.FluidType;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Forge's per-fluid client rendering properties (still/flowing textures, tint).
 *
 * <p>Porting Lib's {@link FluidType} keeps only physical properties, so textures live here:
 * mods register a value per fluid type, and the fluid renderer asks this class. Without a
 * registration the vanilla water textures are used.
 */
@OnlyIn(Dist.CLIENT)
public interface IClientFluidTypeExtensions {

	Map<FluidType, IClientFluidTypeExtensions> REGISTRY = new ConcurrentHashMap<>();

	ResourceLocation DEFAULT_STILL = new ResourceLocation("minecraft", "block/water_still");
	ResourceLocation DEFAULT_FLOWING = new ResourceLocation("minecraft", "block/water_flow");
	ResourceLocation DEFAULT_OVERLAY = new ResourceLocation("minecraft", "block/water_overlay");

	static void register(FluidType type, IClientFluidTypeExtensions extensions) {
		if (type != null && extensions != null) REGISTRY.put(type, extensions);
	}

	/** Forge also accepted the fluid; resolve its type, since Porting Lib keys properties by type. */
	static IClientFluidTypeExtensions of(net.minecraft.world.level.material.Fluid fluid) {
		return of(((io.github.fabricators_of_create.porting_lib.fluids.extensions.FluidStateExtension)
				fluid.defaultFluidState()).getFluidType());
	}

	static IClientFluidTypeExtensions of(FluidType type) {
		return type == null ? DEFAULT : REGISTRY.getOrDefault(type, DEFAULT);
	}

	IClientFluidTypeExtensions DEFAULT = new IClientFluidTypeExtensions() {
	};

	default ResourceLocation getStillTexture() {
		return DEFAULT_STILL;
	}

	default ResourceLocation getFlowingTexture() {
		return DEFAULT_FLOWING;
	}

	default ResourceLocation getOverlayTexture() {
		return DEFAULT_OVERLAY;
	}

	default int getTintColor() {
		return 0xFFFFFFFF;
	}

	/** Per-stack form (Forge's signature); the type-level value is the default. */
	default int getTintColor(io.github.fabricators_of_create.porting_lib.fluids.FluidStack stack) {
		return getTintColor();
	}

	default ResourceLocation getStillTexture(io.github.fabricators_of_create.porting_lib.fluids.FluidStack stack) {
		return getStillTexture();
	}

	default ResourceLocation getFlowingTexture(io.github.fabricators_of_create.porting_lib.fluids.FluidStack stack) {
		return getFlowingTexture();
	}

	default int getTintColor(Object state, Object level, Object pos) {
		return getTintColor();
	}

}
