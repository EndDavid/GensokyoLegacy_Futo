package dev.xkmc.gensokyolegacy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.client.event.ClientRegistration;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.concurrent.Executor;

/**
 * The three client bridges from {@code docs/04-compat-registry.md} (B4 HUD, B5 key mappings,
 * B6 reload listeners).
 *
 * <p>Forge fired the client registration events on the mod bus and kept the results in its own
 * registries. Here the registrars only record into {@link ClientRegistration} (or the event's own
 * table), and these bridges replay them into Fabric's APIs. Every table the mod fills has a bridge
 * here — a table without one would silently do nothing.
 *
 * <p>Ordering requirement: the mod's own initialisation must run before
 * {@link GLClientFabric#onInitializeClient()} so the maps are populated; that is guaranteed once
 * the mod's Fabric entrypoint is wired, since Fabric runs {@code main} entrypoints before
 * {@code client} ones.
 */
public final class GLClientBridges {

	private GLClientBridges() {
	}

	/** B5: hand every recorded key mapping to Fabric so it appears in the controls screen. */
	public static void registerKeyMappings() {
		for (var mapping : ClientRegistration.KEYS.keySet())
			KeyBindingHelper.registerKeyBinding(mapping);
	}

	/** B4: draw recorded overlays after vanilla's HUD. */
	public static void registerOverlays() {
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK
				.register(client -> ForgeGui.tick());
		HudRenderCallback.EVENT.register((graphics, partialTick) -> {
			if (ClientRegistration.OVERLAYS.isEmpty()) return;
			Minecraft minecraft = Minecraft.getInstance();
			if (minecraft.level == null || minecraft.player == null) return;
			ForgeGui gui = new ForgeGui(minecraft.gui);
			int width = minecraft.getWindow().getGuiScaledWidth();
			int height = minecraft.getWindow().getGuiScaledHeight();
			PoseStack pose = graphics.pose();
			for (IGuiOverlay overlay : ClientRegistration.OVERLAYS.values()) {
				pose.pushPose();
				try {
					overlay.render(gui, graphics, partialTick, width, height);
				} catch (RuntimeException e) {
					// One broken overlay must not take the whole HUD down.
					org.slf4j.LoggerFactory.getLogger("GensokyoLegacy").error("HUD overlay failed", e);
				} finally {
					pose.popPose();
				}
			}
		});
	}

	/** B6: F3+T should reload whatever the mod registered. */
	public static void registerReloadListeners() {
		var helper = ResourceManagerHelper.get(PackType.CLIENT_RESOURCES);
		int index = 0;
		for (PreparableReloadListener listener : ClientRegistration.RELOAD_LISTENERS)
			helper.registerReloadListener(new Identified(listener, index++));
	}

	/** Wraps a plain listener so Fabric can identify it. */
	private record Identified(PreparableReloadListener delegate, int index) implements IdentifiableResourceReloadListener {

		@Override
		public ResourceLocation getFabricId() {
			return new ResourceLocation("gensokyolegacy", "client_listener_" + index);
		}

		@Override
		public java.util.concurrent.CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager,
																  ProfilerFiller preparationsProfiler,
																  ProfilerFiller reloadProfiler,
																  Executor backgroundExecutor, Executor gameExecutor) {
			return delegate.reload(barrier, manager, preparationsProfiler, reloadProfiler,
					backgroundExecutor, gameExecutor);
		}

		@Override
		public String getName() {
			return delegate.getName();
		}

	}


	/** B9: tinted blocks and items. */
	public static void registerColorProviders() {
		net.minecraftforge.client.event.RegisterColorHandlersEvent.BLOCK_COLORS
				.forEach((block, color) -> net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK
						.register(color, block));
		net.minecraftforge.client.event.RegisterColorHandlersEvent.ITEM_COLORS
				.forEach((item, color) -> net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM
						.register(color, item));
	}

	/** B10: item icon overlays (the mod's danmaku decoration). */
	public static void registerItemDecorations() {
		if (net.minecraftforge.client.event.RegisterItemDecorationsEvent.ENTRIES.isEmpty()) return;
		io.github.fabricators_of_create.porting_lib.item.api.client.callbacks.ItemDecorationsCallback.EVENT
				.register(decorators -> {
					for (var entry : net.minecraftforge.client.event.RegisterItemDecorationsEvent.ENTRIES) {
						var forge = entry.decorator();
						// Porting Lib's decorator declares render() as a default method, so it is not a
						// functional interface; override it explicitly.
						io.github.fabricators_of_create.porting_lib.item.api.client.IItemDecorator decorator =
								new io.github.fabricators_of_create.porting_lib.item.api.client.IItemDecorator() {
									@Override
									public boolean render(net.minecraft.client.gui.GuiGraphics graphics,
														  net.minecraft.client.gui.Font font,
														  net.minecraft.world.item.ItemStack stack,
														  int x, int y) {
										return forge.render(graphics, font, stack, x, y);
									}
								};
						decorators.computeIfAbsent(entry.item(), k -> new java.util.ArrayList<>())
								.add(decorator);
					}
				});
	}

	/** B11: particle providers, including the ones that need the stitched sprite set. */
	public static void registerParticleProviders() {
		var registry = net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.getInstance();
		net.minecraftforge.client.event.RegisterParticleProvidersEvent.PROVIDERS
				.forEach((type, provider) -> registerParticle(registry, type, provider));
		net.minecraftforge.client.event.RegisterParticleProvidersEvent.SPRITE_SETS
				.forEach((type, registration) -> registerSpriteParticle(registry, type, registration));
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void registerParticle(
			net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry registry,
			net.minecraft.core.particles.ParticleType<?> type,
			net.minecraft.client.particle.ParticleProvider<?> provider) {
		registry.register((net.minecraft.core.particles.ParticleType) type,
				(net.minecraft.client.particle.ParticleProvider) provider);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void registerSpriteParticle(
			net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry registry,
			net.minecraft.core.particles.ParticleType<?> type,
			net.minecraftforge.client.event.RegisterParticleProvidersEvent.SpriteParticleRegistration<?> registration) {
		registry.register((net.minecraft.core.particles.ParticleType) type,
				(net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.PendingParticleFactory)
						spriteSet -> registration.create(spriteSet));
	}

}
