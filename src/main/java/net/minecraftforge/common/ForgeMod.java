package net.minecraftforge.common;

import com.jamieswhiteshirt.reachentityattributes.ReachEntityAttributes;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attribute;

/**
 * Forge's own game content. Only the two reach attributes are populated: this port takes them
 * from Porting Lib's reach-entity-attributes instead of registering a second set, so anything
 * reading {@code ForgeMod.BLOCK_REACH} sees the same attribute the reach logic uses.
 */
public class ForgeMod {

	public static final Holder<Attribute> BLOCK_REACH =
			BuiltInRegistries.ATTRIBUTE.wrapAsHolder(ReachEntityAttributes.REACH);

	public static final Holder<Attribute> ENTITY_REACH =
			BuiltInRegistries.ATTRIBUTE.wrapAsHolder(ReachEntityAttributes.ATTACK_RANGE);

	public static final Holder<Attribute> SWIM_SPEED =
			BuiltInRegistries.ATTRIBUTE.wrapAsHolder(
					io.github.fabricators_of_create.porting_lib.attributes.PortingLibAttributes.SWIM_SPEED);

	public static final Holder<Attribute> ENTITY_GRAVITY =
			BuiltInRegistries.ATTRIBUTE.wrapAsHolder(
					io.github.fabricators_of_create.porting_lib.attributes.PortingLibAttributes.ENTITY_GRAVITY);

	public static final Holder<Attribute> STEP_HEIGHT_ADDITION =
			BuiltInRegistries.ATTRIBUTE.wrapAsHolder(
					io.github.fabricators_of_create.porting_lib.attributes.PortingLibAttributes.STEP_HEIGHT_ADDITION);

	/**
	 * Forge's lava {@code FluidType}. Porting Lib resolves the type through the fluid state, so this
	 * is a supplier rather than a registry object: it always answers with the type the loaded fluid
	 * actually uses (including a datapack override).
	 */
	public static final java.util.function.Supplier<io.github.fabricators_of_create.porting_lib.fluids.FluidType>
			LAVA_TYPE = () -> ((io.github.fabricators_of_create.porting_lib.fluids.extensions.FluidStateExtension)
			net.minecraft.world.level.material.Fluids.LAVA.defaultFluidState()).getFluidType();

	private ForgeMod() {
	}

}
