package dev.xkmc.gensokyolegacy.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.EntityAttributeCreationEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;

/**
 * Replays Forge's entity registration tables into Fabric's registries.
 *
 * <p>Without these the mod's mobs have no renderer (invisible), no attributes (spawning throws) and
 * its mob layers never attach — which reads as "the entities are not registered at all".
 */
public final class EntityBridges {

	private static final Logger LOGGER = LogManager.getLogger("gensokyolegacy");

	private EntityBridges() {
	}

	/** B12: entity renderers. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void registerRenderers() {
		int count = 0;
		for (Map.Entry<EntityType<?>, EntityRendererProvider<?>> entry
				: EntityRenderersEvent.RENDERERS.entrySet()) {
			net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(
					(EntityType) entry.getKey(), (EntityRendererProvider) entry.getValue());
			count++;
		}
		LOGGER.info("Registered {} entity renderers", count);
	}

	/** B13: model layers (body meshes) for the custom entity models. */
	public static void registerModelLayers() {
		int count = 0;
		for (var entry : EntityRenderersEvent.LAYERS.entrySet()) {
			net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry
					.registerModelLayer(entry.getKey(), entry.getValue()::get);
			count++;
		}
		LOGGER.info("Registered {} entity model layers", count);
	}

	/** B14: default attribute supplies; without them a spawned mob throws while being created. */
	public static void registerAttributes() {
		int count = 0;
		for (var entry : EntityAttributeCreationEvent.MAP.entrySet()) {
			net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry
					.register(entry.getKey(), entry.getValue());
			count++;
		}
		LOGGER.info("Registered {} entity attribute supplies", count);
	}

	/** B15: client tooltip components (alchemy pot contents, doll loadout, hakkero). */
	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void registerTooltipFactories() {
		int count = 0;
		for (var entry : RegisterClientTooltipComponentFactoriesEvent.FACTORIES.entrySet()) {
			Class type = entry.getKey();
			java.util.function.Function factory = entry.getValue();
			net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback.EVENT.register(component ->
					type.isInstance(component) ? (net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent)
							factory.apply(component) : null);
			count++;
		}
		LOGGER.info("Registered {} tooltip component factories", count);
	}

}
