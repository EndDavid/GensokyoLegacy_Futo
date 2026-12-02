package net.minecraftforge.common;

import dev.xkmc.gensokyolegacy.mixin.SpawnEggItemAccessor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.SpawnEggItem;

import java.util.function.Supplier;

/**
 * Forge's spawn egg, built from an entity-type supplier because the egg is registered before the
 * entity type exists.
 *
 * <p>Vanilla keeps the type in a private final field and reads it in {@code requiredFeatures()},
 * which the creative tab calls while collecting items — a null there is a crash, not a fallback.
 * The supplier is therefore resolved once, as soon as the entity types are registered
 * ({@link #resolveType()}), and the field is written through {@link SpawnEggItemAccessor}.
 */
public class ForgeSpawnEggItem extends SpawnEggItem {

	private final Supplier<? extends EntityType<? extends Mob>> typeSupplier;

	public ForgeSpawnEggItem(Supplier<? extends EntityType<? extends Mob>> type, int background, int highlight,
							 net.minecraft.world.item.Item.Properties properties) {
		// The type is filled in by resolveType(); vanilla needs *some* value to construct.
		super(null, background, highlight, properties);
		this.typeSupplier = type;
	}

	/** Called after the entity types are registered; safe to call more than once. */
	public void resolveType() {
		SpawnEggItemAccessor accessor = (SpawnEggItemAccessor) this;
		if (accessor.gensokyolegacy$getDefaultType() != null) return;
		EntityType<? extends Mob> type = typeSupplier.get();
		if (type == null) return;
		accessor.gensokyolegacy$setDefaultType(type);
		// The constructor indexed this egg under a null key; move it to the real type.
		var byId = SpawnEggItemAccessor.gensokyolegacy$byId();
		byId.remove(null);
		byId.put(type, this);
	}

	@Override
	@SuppressWarnings("unchecked")
	public EntityType<? extends Mob> getType(net.minecraft.nbt.CompoundTag tag) {
		return (EntityType<? extends Mob>) (EntityType<?>)
				((SpawnEggItemAccessor) this).gensokyolegacy$getDefaultType();
	}

}
