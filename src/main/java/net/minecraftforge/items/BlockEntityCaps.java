package net.minecraftforge.items;

import net.minecraft.world.item.ItemStack;

/**
 * Item-handler capability lookup for block entities.
 *
 * <p>Forge resolved this through the capability system ({@code be.getCapability(ITEM_HANDLER)}).
 * This port keeps a small registry instead: a block entity type opts in once, and lookups are a
 * map read. Only the inventories that are <em>not</em> vanilla {@code Container}s need it —
 * those are already handled by {@code AbstractContainerMenu#getRedstoneSignalFromBlockEntity}.
 */
public final class BlockEntityCaps {

	private static final java.util.Map<net.minecraft.world.level.block.entity.BlockEntityType<?>,
			java.util.function.Function<net.minecraft.world.level.block.entity.BlockEntity, IItemHandler>> PROVIDERS =
			new java.util.concurrent.ConcurrentHashMap<>();

	private BlockEntityCaps() {
	}

	public static <T extends net.minecraft.world.level.block.entity.BlockEntity> void register(
			net.minecraft.world.level.block.entity.BlockEntityType<T> type,
			java.util.function.Function<T, IItemHandler> factory) {
		PROVIDERS.put(type, be -> factory.apply((T) be));
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static IItemHandler get(net.minecraft.world.level.block.entity.BlockEntity be) {
		java.util.function.Function fn = PROVIDERS.get(be.getType());
		if (fn != null) return (IItemHandler) fn.apply(be);
		// Forge's BlockEntity capability patch resolved every vanilla/modded Container to an
		// InvWrapper; the port keeps that fallback so chests/barrels work without registration.
		if (be instanceof net.minecraft.world.Container c)
			return new net.minecraftforge.items.wrapper.InvWrapper(c);
		return null;
	}

}
