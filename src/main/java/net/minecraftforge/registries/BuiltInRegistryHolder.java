package net.minecraftforge.registries;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

/**
 * Forge patched {@code builtInRegistryHolder()} onto {@link Item}, {@link Block}, {@link Fluid} and
 * {@link EntityType} so call sites could get a {@link Holder} without a registry lookup. The port
 * cannot add methods to vanilla classes, so the same conversion lives here and call sites use it.
 */
public final class BuiltInRegistryHolder {

	private BuiltInRegistryHolder() {
	}

	/** Dispatch form, for call sites that used Forge's patched method on a mixed-type field. */
	public static Holder<?> of(Object value) {
		if (value instanceof Item item) return of(item);
		if (value instanceof Block block) return of(block);
		if (value instanceof Fluid fluid) return of(fluid);
		if (value instanceof EntityType<?> type) return of(type);
		throw new IllegalArgumentException("No built-in registry for " + value);
	}

	public static Holder<Item> of(Item item) {
		return BuiltInRegistries.ITEM.wrapAsHolder(item);
	}

	public static Holder<Block> of(Block block) {
		return BuiltInRegistries.BLOCK.wrapAsHolder(block);
	}

	public static Holder<Fluid> of(Fluid fluid) {
		return BuiltInRegistries.FLUID.wrapAsHolder(fluid);
	}

	public static Holder<EntityType<?>> of(EntityType<?> type) {
		return BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type);
	}

}
