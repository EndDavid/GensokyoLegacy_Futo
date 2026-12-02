package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/**
 * The raw attribute map of an entity.
 *
 * <p>Vanilla has no API to add an attribute to an entity that its type supplier did not declare;
 * inserting into this map is the equivalent of Forge's {@code EntityAttributeModificationEvent},
 * and lets the l2damagetracker attributes exist without rebuilding every attribute supplier.
 */
@Mixin(AttributeMap.class)
public interface AttributeMapAccessor {

	@Accessor("attributes")
	Map<Attribute, AttributeInstance> gensokyolegacy$attributes();

}
