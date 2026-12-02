package dev.xkmc.gensokyolegacy.client;

import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Client half of the deferred setup.
 *
 * <p>Everything here references client-only classes, so it must not be reachable from the common
 * entrypoint: a dedicated server cannot even load such a class. {@code GensokyoLegacy} calls this
 * through {@code DistExecutor}.
 */
public final class ClientSetupHooks {

	private ClientSetupHooks() {
	}

	/**
	 * First client tick, used as the deferred setup trigger. The lambda that narrows it to a client
	 * tick lives here, not in {@code GensokyoLegacy}: a synthetic lambda method with a {@code Minecraft}
	 * parameter declared on the common entrypoint class is exactly what made the dedicated server fail
	 * to register its subscribers (ADR 0001).
	 */
	public static void runOnFirstClientTick(Runnable task) {
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK
				.register(client -> task.run());
	}

	public static void run() {
		var context = FMLJavaModLoadingContext.get();
		context.getModEventBus().post(new EntityRenderersEvent.RegisterRenderers());
		context.getModEventBus().post(new EntityRenderersEvent.RegisterLayerDefinitions());
		context.getModEventBus().post(new RegisterClientTooltipComponentFactoriesEvent());

		EntityBridges.registerRenderers();
		EntityBridges.registerModelLayers();
		EntityBridges.registerTooltipFactories();

		// Attach hat/wing layers to every living renderer, including ones from other mods.
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
				(type, renderer, helper, registrationContext) ->
						GLClient.addCharacterLayers(type, renderer));
	}

}
