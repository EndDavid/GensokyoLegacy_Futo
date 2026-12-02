package net.minecraftforge.client.event;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fired so mods can give their entity types attributes. Recorded here; the attribute bridge
 * replays it through Fabric's {@code FabricDefaultAttributeRegistry}.
 */
public class EntityAttributeCreationEvent extends Event implements IModBusEvent {

	public static final Map<EntityType<? extends LivingEntity>, AttributeSupplier> MAP = new LinkedHashMap<>();

	public void put(EntityType<? extends LivingEntity> type, AttributeSupplier supplier) {
		MAP.put(type, supplier);
	}

}
