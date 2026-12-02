package net.minecraftforge.common.crafting;

import net.minecraft.world.item.crafting.Ingredient;

import java.util.stream.Stream;

/**
 * Forge's ingredient base: keeps vanilla's {@link Value} plumbing and adds the two questions the
 * loader asked of every ingredient (is it simple, how is it serialised).
 */
public abstract class AbstractIngredient extends Ingredient {

	protected AbstractIngredient() {
		super(Stream.empty());
	}

	protected AbstractIngredient(Stream<? extends Value> values) {
		super(values);
	}

	public abstract boolean isSimple();

	public abstract IIngredientSerializer<? extends Ingredient> getSerializer();

}
