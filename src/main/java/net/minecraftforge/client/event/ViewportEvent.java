package net.minecraftforge.client.event;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraftforge.eventbus.api.Event;

/**
 * Viewport events; only the fog hook is used by the mod so far. Fabric has no fog callback, so
 * the bridge posts this from a mixin on {@code FogRenderer}.
 */
public class ViewportEvent extends Event {

	protected final Camera camera;

	public ViewportEvent(Camera camera) {
		this.camera = camera;
	}

	public Camera getCamera() {
		return camera;
	}

	public static class RenderFog extends ViewportEvent {

		private final FogRenderer.FogMode mode;
		private final net.minecraft.world.level.material.FogType fogType;
		private final float partialTick;
		private float farPlaneDistance;

		public RenderFog(Camera camera, FogRenderer.FogMode mode, float partialTick, float farPlaneDistance,
						 net.minecraft.world.level.material.FogType fogType) {
			super(camera);
			this.mode = mode;
			this.fogType = fogType;
			this.partialTick = partialTick;
			this.farPlaneDistance = farPlaneDistance;
		}

		/** Forge exposed vanilla's {@code FogType} (LAVA/WATER/POWDER_SNOW) on the event. */
		public net.minecraft.world.level.material.FogType getType() {
			return fogType;
		}

		public FogRenderer.FogMode getMode() {
			return mode;
		}

		public float getPartialTick() {
			return partialTick;
		}

		public float getFarPlaneDistance() {
			return farPlaneDistance;
		}

		public void setFarPlaneDistance(float farPlaneDistance) {
			this.farPlaneDistance = farPlaneDistance;
		}

	}
	public static class ComputeCameraAngles extends ViewportEvent {

		private final float partialTick;
		private float yaw;
		private float pitch;
		private float roll;

		public ComputeCameraAngles(Camera camera, float partialTick, float yaw, float pitch, float roll) {
			super(camera);
			this.partialTick = partialTick;
			this.yaw = yaw;
			this.pitch = pitch;
			this.roll = roll;
		}

		public float getPartialTick() {
			return partialTick;
		}

		public float getYaw() {
			return yaw;
		}

		public void setYaw(float yaw) {
			this.yaw = yaw;
		}

		public float getPitch() {
			return pitch;
		}

		public void setPitch(float pitch) {
			this.pitch = pitch;
		}

		public float getRoll() {
			return roll;
		}

		public void setRoll(float roll) {
			this.roll = roll;
		}

	}

}
