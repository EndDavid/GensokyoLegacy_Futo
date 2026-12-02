package net.minecraftforge.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/** Fired around a living entity's render pass; cancelling skips the entity. */
@Cancelable
public class RenderLivingEvent extends Event {

	private final LivingEntity entity;
	private final EntityRenderDispatcher renderer;
	private final MultiBufferSource bufferSource;
	private final PoseStack poseStack;
	private final int packedLight;

	public RenderLivingEvent(LivingEntity entity, EntityRenderDispatcher renderer, MultiBufferSource bufferSource,
							 PoseStack poseStack, int packedLight) {
		this.entity = entity;
		this.renderer = renderer;
		this.bufferSource = bufferSource;
		this.poseStack = poseStack;
		this.packedLight = packedLight;
	}

	public LivingEntity getEntity() {
		return entity;
	}

	public EntityRenderDispatcher getRenderer() {
		return renderer;
	}

	public MultiBufferSource getMultiBufferSource() {
		return bufferSource;
	}

	public PoseStack getPoseStack() {
		return poseStack;
	}

	public int getPackedLight() {
		return packedLight;
	}


	/** Fired after the entity is drawn. */
	public static class Post extends RenderLivingEvent {

		public Post(LivingEntity entity, EntityRenderDispatcher renderer, MultiBufferSource bufferSource,
					PoseStack poseStack, int packedLight) {
			super(entity, renderer, bufferSource, poseStack, packedLight);
		}

	}

	/** Fired before the entity is drawn; cancelling skips it. */
	public static class Pre extends RenderLivingEvent {

		public Pre(LivingEntity entity, EntityRenderDispatcher renderer, MultiBufferSource bufferSource,
				   PoseStack poseStack, int packedLight) {
			super(entity, renderer, bufferSource, poseStack, packedLight);
		}

	}

}
