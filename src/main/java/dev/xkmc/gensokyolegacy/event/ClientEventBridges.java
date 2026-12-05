package dev.xkmc.gensokyolegacy.event;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Posts the client-only Forge events from client mixins. This class must never load on a dedicated
 * server: it is only referenced from mixins listed in the {@code client} section of
 * {@code gensokyolegacy.mixins.json}.
 */
public final class ClientEventBridges {

	private ClientEventBridges() {
	}

	/** Dev counters read by the {@code -Pglevent} harness; never used in gameplay code. */
	public static int firedInteraction, firedScroll, firedRenderHand, firedScreenEffect, firedRenderFog, firedFov, firedCameraAngles;

	/**
	 * {@code InputEvent.InteractionKeyMappingTriggered}. Forge fired it from the patched
	 * {@code Minecraft#startAttack}/{@code #startUseItem}; a cancelled event means the click must
	 * not reach the body. Swallowing the whole vanilla method also swallows the arm swing, which is
	 * what {@code setSwingHand(false)} asked for.
	 */
	public static boolean postInteractionKey(boolean attack, InteractionHand hand) {
		InputEvent.InteractionKeyMappingTriggered event =
				new InputEvent.InteractionKeyMappingTriggered(attack, hand);
		MinecraftForge.EVENT_BUS.post(event);
		firedInteraction++;
		return event.isCanceled();
	}

	/**
	 * {@code InputEvent.MouseScrollingEvent}. Forge fired it in {@code MouseHandler#onScroll} with
	 * the already sensitivity-scaled delta; the item selector consumes the scroll by cancelling.
	 */
	public static boolean postScroll(double delta) {
		InputEvent.MouseScrollingEvent event = new InputEvent.MouseScrollingEvent(delta);
		MinecraftForge.EVENT_BUS.post(event);
		firedScroll++;
		return event.isCanceled();
	}

	/**
	 * {@code InputEvent.MouseButton.Pre}. Forge fired this before the vanilla mouse button handling;
	 * the selector wheel cancels it while it is open, so the click must not reach the hotbar.
	 */
	public static boolean postMouseButton(int button, int action, int modifiers) {
		InputEvent.MouseButton.Pre event = new InputEvent.MouseButton.Pre(button, action, modifiers);
		MinecraftForge.EVENT_BUS.post(event);
		return event.isCanceled();
	}

	/** {@code InputEvent.Key}; the selector wheel listens for its arrow keys through this event. */
	public static void postKey(int key, int scancode, int action, int modifiers) {
		MinecraftForge.EVENT_BUS.post(new InputEvent.Key(key, scancode, action, modifiers));
	}

	/** {@code RenderHandEvent}. Forge fired it per hand before the first-person hand was drawn. */
	public static boolean postRenderHand(InteractionHand hand, ItemStack stack) {
		RenderHandEvent event = new RenderHandEvent(hand, stack);
		MinecraftForge.EVENT_BUS.post(event);
		firedRenderHand++;
		return event.isCanceled();
	}

	/**
	 * {@code RenderBlockScreenEffectEvent}. Forge fired it before an overlay (fire, water, block)
	 * was drawn; the lava-affinity handler cancels the fire one.
	 */
	public static boolean postBlockScreenEffect(RenderBlockScreenEffectEvent.OverlayType type, BlockState state) {
		RenderBlockScreenEffectEvent event = new RenderBlockScreenEffectEvent(type, state);
		MinecraftForge.EVENT_BUS.post(event);
		firedScreenEffect++;
		return event.isCanceled();
	}

	/**
	 * {@code ViewportEvent.RenderFog}. Forge fired it after the fog data was computed and used the
	 * event's far plane when it was cancelled. 1.20.1's {@code FogRenderer#setupFog} already wrote
	 * the values to the render system, so a cancelled event rewrites the far plane.
	 */
	public static void postRenderFog(Camera camera, FogRenderer.FogMode mode, float partialTick) {
		FogType type = camera.getFluidInCamera();
		ViewportEvent.RenderFog event = new ViewportEvent.RenderFog(camera, mode, partialTick,
				RenderSystem.getShaderFogEnd(), type);
		MinecraftForge.EVENT_BUS.post(event);
		firedRenderFog++;
		if (event.isCanceled()) RenderSystem.setShaderFogEnd(event.getFarPlaneDistance());
	}

	/** {@code ComputeFovModifierEvent}. Forge fired it while the local player's FOV was computed. */
	public static float postFov(Player player, float fov) {
		ComputeFovModifierEvent event = new ComputeFovModifierEvent(player, fov);
		MinecraftForge.EVENT_BUS.post(event);
		firedFov++;
		return event.getFovModifier();
	}
	/** {@code ViewportEvent.ComputeCameraAngles}: lets listeners override yaw/pitch for the frame. */
	public static ViewportEvent.ComputeCameraAngles postCameraAngles(Camera camera, float partialTick) {
		ViewportEvent.ComputeCameraAngles event = new ViewportEvent.ComputeCameraAngles(
				camera, partialTick, camera.getYRot(), camera.getXRot(), 0);
		MinecraftForge.EVENT_BUS.post(event);
		firedCameraAngles++;
		return event;
	}

}
