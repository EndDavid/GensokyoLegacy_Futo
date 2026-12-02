package dev.xkmc.fastprojectileapi.render;

import dev.xkmc.fastprojectileapi.FastProjectileAPI;
import dev.xkmc.l2serial.util.Wrappers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = FastProjectileAPI.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ProjectileRenderHelper {

	public static final List<ClientObjectCache.Provider> LIST = new ArrayList<>();

	private static RenderQueue QUEUE;

	public static synchronized void setup() {
		ProjTypeHolder.setup();
		QUEUE = new RenderQueue();
	}

	public static <T extends RenderableProjectileType<T, I>, I> Collection<I> setOf(ProjTypeHolder<T, I> key) {
		return QUEUE.setOf(key);
	}

	public static <T extends RenderableProjectileType<T, I>, I> void add(ProjTypeHolder<T, I> key, I ins) {
		setOf(key).add(ins);
	}

	@SubscribeEvent
	public static void clientTick(TickEvent.LevelTickEvent event) {
		var level = Minecraft.getInstance().level;
		if (level != event.level || event.phase == TickEvent.Phase.START) return;
		for (var e : LIST) {
			e.get(level).tick();
		}
	}

	@SubscribeEvent
	public static void renderLate(RenderLevelStageEvent event) {
		if (System.getProperty("gl.cointest") != null) {
			org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
					"latetrace stage={} queue={}", event.getStage(), QUEUE != null);
		}
		var level = Minecraft.getInstance().level;
		if (level == null) return;
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
			var buffer = Minecraft.getInstance().renderBuffers().bufferSource();
			for (var e : LIST) {
				e.get(level).renderAll(event.getCamera(), event.getFrustum(), event.getPoseStack(), event.getPartialTick(), buffer);
			}
			QUEUE.flush(buffer);
			buffer.endLastBatch();
		}
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
			var buffer = Minecraft.getInstance().renderBuffers().bufferSource();
			QUEUE.flush(buffer);
			buffer.endLastBatch();
		}
	}

	private static class RenderQueue {

		private final ArrayList<?>[] lists = new ArrayList<?>[ProjTypeHolder.HOLDERS.size()];

		public <I> ArrayList<I> setOf(ProjTypeHolder<?, I> key) {
			if (lists[key.index] == null) {
				lists[key.index] = new ArrayList<>();
			}
			return Wrappers.cast(lists[key.index]);
		}

		public void flush(MultiBufferSource.BufferSource buffer) {
			if (System.getProperty("gl.cointest") != null) {
				int total = 0;
				for (var l : lists) if (l != null) total += l.size();
				org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy")
						.info("flushtrace queued={}", total);
			}
			int n = lists.length;
			for (int i = 0; i < n; i++) {
				var list = lists[i];
				lists[i] = null;
				if (list != null) {
					ProjTypeHolder.HOLDERS.get(i).type.start(buffer, Wrappers.cast(list));
				}
			}
		}

	}

}
