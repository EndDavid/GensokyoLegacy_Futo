package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.SpawnEggItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Vanilla keeps the egg's entity type in a private final field and dereferences it in
 * {@code requiredFeatures()}, which the creative-tab code calls. Forge's egg is built from a
 * supplier before the entity type exists, so the field has to be written once registration is done.
 */
@Mixin(SpawnEggItem.class)
public interface SpawnEggItemAccessor {

	@Mutable
	@Accessor("defaultType")
	void gensokyolegacy$setDefaultType(EntityType<?> type);

	@Accessor("defaultType")
	EntityType<?> gensokyolegacy$getDefaultType();

	/** Vanilla's type -> egg index, keyed by the same field the constructor wrote. */
	@Accessor("BY_ID")
	static java.util.Map<EntityType<? extends net.minecraft.world.entity.Mob>, SpawnEggItem>
			gensokyolegacy$byId() {
		throw new AssertionError();
	}

}
