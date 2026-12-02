package dev.xkmc.gensokyolegacy.client;

import io.github.fabricators_of_create.porting_lib.fluids.FluidType;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;

/**
 * Client-only fluid rendering setup.
 *
 * <p>This deliberately lives outside {@code FluidBuilder}: that class is loaded on the dedicated
 * server too, and Fabric's dev class loader refuses to load client-only classes there. Keeping the
 * references in this class means they are only touched when the client branch actually runs.
 */
public final class FluidRendering {

	private FluidRendering() {
	}

	public static void register(Fluid source, Fluid flowing, FluidType type, RenderType layer) {
		var extensions = IClientFluidTypeExtensions.of(type);
		var handler = new SimpleFluidRenderHandler(
				extensions.getStillTexture(), extensions.getFlowingTexture(),
				extensions.getOverlayTexture(), extensions.getTintColor());
		FluidRenderHandlerRegistry.INSTANCE.register(source, flowing, handler);
	}

}
