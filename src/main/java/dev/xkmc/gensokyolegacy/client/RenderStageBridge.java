package dev.xkmc.gensokyolegacy.client;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Posts Forge's {@link RenderLevelStageEvent} from Fabric's world render hooks.
 *
 * <p>Several renderers only enqueue work while the level is drawn and flush it from a stage event
 * — the danmaku projectile queue is one. Nothing posted the event in the port, so those queues were
 * never flushed: the entity existed, its renderer ran, and still nothing appeared on screen.
 */
public final class RenderStageBridge {

	private RenderStageBridge() {
	}

	private static int posts = 0;

	public static void register() {
		org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info("stagetrace: registered");
		WorldRenderEvents.AFTER_ENTITIES.register(context -> post(RenderLevelStageEvent.Stage.AFTER_ENTITIES, context));
		WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> post(RenderLevelStageEvent.Stage.AFTER_PARTICLES, context));
	}

	private static void post(RenderLevelStageEvent.Stage stage,
							 net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext context) {
		var client = Minecraft.getInstance();
		if (client.level == null) return;
		if (System.getProperty("gl.cointest") != null && posts++ < 4) {
			org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info("stagetrace: post {}", stage);
		}
		try {
			var event = new RenderLevelStageEvent(stage, client.levelRenderer,
					context.matrixStack(), context.projectionMatrix(), 0,
					context.tickDelta(), context.camera(), context.frustum());
			// global bus: RenderLevelStageEvent is not an IModBusEvent (see SubscriberRegistry)
			net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
		} catch (Throwable t) {
			GensokyoLegacy.LOGGER.error("Could not post render stage {}", stage, t);
		}
	}

}
