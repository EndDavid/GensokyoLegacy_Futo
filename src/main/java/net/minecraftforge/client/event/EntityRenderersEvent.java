package net.minecraftforge.client.event;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Fired so mods can register entity renderers, their model layers and extra render layers.
 *
 * <p>Everything is recorded here; the client bridges replay it through Fabric's registries
 * ({@code EntityRendererRegistry}, {@code EntityModelLayerRegistry} and
 * {@code LivingEntityFeatureRendererRegistrationCallback}). A table without a bridge is dead code.
 */
public class EntityRenderersEvent extends Event implements IModBusEvent {

	public static final Map<EntityType<?>, EntityRendererProvider<?>> RENDERERS = new LinkedHashMap<>();
	public static final Map<ModelLayerLocation, Supplier<LayerDefinition>> LAYERS = new LinkedHashMap<>();

	public static class RegisterRenderers extends EntityRenderersEvent {

		public <T extends net.minecraft.world.entity.Entity> void registerEntityRenderer(
				EntityType<? extends T> type, EntityRendererProvider<T> provider) {
			RENDERERS.put(type, provider);
		}

	}

	public static class RegisterLayerDefinitions extends EntityRenderersEvent {

		public void registerLayerDefinition(ModelLayerLocation location, Supplier<LayerDefinition> supplier) {
			LAYERS.put(location, supplier);
		}

	}

	/**
	 * Forge handed the live renderer maps to this event. Fabric exposes the same information through
	 * {@code LivingEntityFeatureRendererRegistrationCallback}, so the mod's layer hook is invoked
	 * from the bridge instead of from an event instance.
	 */
	public static class AddLayers extends EntityRenderersEvent {

	}

}
