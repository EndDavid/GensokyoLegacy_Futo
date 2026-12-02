package net.minecraftforge.fluids;

import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Forge's fluid-container helpers, reimplemented on this port's {@link IFluidHandler} vocabulary.
 *
 * <p>Forge resolved containers through the item capability system. Porting Lib's transfer API
 * models the same thing, but its {@code FluidUtil} only carries a translation helper, so the
 * container step is done here with a small registry: vanilla buckets are built in, mods (the
 * hex brews) register their own wrappers.
 */
public final class FluidUtil {

	private static final Map<Item, Function<ItemStack, IFluidHandlerItem>> CONTAINERS = new HashMap<>();
	private static final int BUCKET_VOLUME = 1000;

	static {
		register(Items.BUCKET, BucketWrapper::new);
		register(Items.WATER_BUCKET, BucketWrapper::new);
		register(Items.LAVA_BUCKET, BucketWrapper::new);
	}

	private FluidUtil() {
	}

	/** Mod-side hook: teach the helper about a custom container item. */
	public static void register(Item item, Function<ItemStack, IFluidHandlerItem> factory) {
		CONTAINERS.put(item, factory);
	}

	public static Optional<IFluidHandlerItem> getFluidHandler(ItemStack stack) {
		if (stack.isEmpty()) return Optional.empty();
		Function<ItemStack, IFluidHandlerItem> factory = CONTAINERS.get(stack.getItem());
		return factory == null ? Optional.empty() : Optional.of(factory.apply(stack));
	}

	public static Optional<FluidStack> getFluidContained(ItemStack stack) {
		return getFluidHandler(stack)
				.map(handler -> handler.drain(Integer.MAX_VALUE, FluidAction.SIMULATE))
				.filter(fluid -> !fluid.isEmpty());
	}

	public static FluidActionResult tryEmptyContainer(ItemStack container, IFluidHandler destination,
													  int maxAmount, Player player, boolean doTransfer) {
		Optional<IFluidHandlerItem> opt = getFluidHandler(container.copy());
		if (opt.isEmpty()) return FluidActionResult.FAILURE;
		IFluidHandlerItem handler = opt.get();

		FluidStack drainable = handler.drain(maxAmount, FluidAction.SIMULATE);
		if (drainable.isEmpty()) return FluidActionResult.FAILURE;
		int filled = destination.fill(drainable, FluidAction.SIMULATE);
		if (filled <= 0) return FluidActionResult.FAILURE;
		if (!doTransfer) return new FluidActionResult(handler.getContainer());

		FluidStack drained = handler.drain(filled, FluidAction.EXECUTE);
		destination.fill(drained, FluidAction.EXECUTE);
		return new FluidActionResult(handler.getContainer(), drained);
	}

	public static FluidActionResult tryFillContainer(ItemStack container, IFluidHandler source,
													 int maxAmount, Player player, boolean doTransfer) {
		Optional<IFluidHandlerItem> opt = getFluidHandler(container.copy());
		if (opt.isEmpty()) return FluidActionResult.FAILURE;
		IFluidHandlerItem handler = opt.get();

		FluidStack drainable = source.drain(maxAmount, FluidAction.SIMULATE);
		if (drainable.isEmpty()) return FluidActionResult.FAILURE;
		int filled = handler.fill(drainable, FluidAction.SIMULATE);
		if (filled <= 0) return FluidActionResult.FAILURE;
		if (!doTransfer) return new FluidActionResult(handler.getContainer());

		FluidStack drained = source.drain(filled, FluidAction.EXECUTE);
		handler.fill(drained, FluidAction.EXECUTE);
		return new FluidActionResult(handler.getContainer(), drained);
	}

	public static FluidActionResult tryEmptyContainerAndStow(ItemStack container, IFluidHandler destination,
															 IItemHandler inventory, int maxAmount,
															 Player player, boolean doTransfer) {
		FluidActionResult result = tryEmptyContainer(container, destination, maxAmount, player, doTransfer);
		return doTransfer ? stow(result, inventory) : result;
	}

	public static FluidActionResult tryFillContainerAndStow(ItemStack container, IFluidHandler source,
															IItemHandler inventory, int maxAmount,
															Player player, boolean doTransfer) {
		FluidActionResult result = tryFillContainer(container, source, maxAmount, player, doTransfer);
		return doTransfer ? stow(result, inventory) : result;
	}

	/** Puts the resulting container into the inventory; returns the remainder to keep in hand. */
	private static FluidActionResult stow(FluidActionResult result, IItemHandler inventory) {
		if (!result.isSuccess() || inventory == null) return result;
		ItemStack remainder = ItemHandlerHelper.insertItemStacked(inventory, result.getResult(), false);
		return new FluidActionResult(remainder, result.getFluidStack());
	}

	/** Vanilla bucket as a one-tank handler (1000 mB). */
	private static final class BucketWrapper implements IFluidHandlerItem {

		private ItemStack stack;

		BucketWrapper(ItemStack stack) {
			this.stack = stack;
		}

		@Override
		public ItemStack getContainer() {
			return stack;
		}

		@Override
		public int getTanks() {
			return 1;
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			Fluid contained = containedFluid();
			return contained == null ? FluidStack.EMPTY : new FluidStack(contained, BUCKET_VOLUME);
		}

		private Fluid containedFluid() {
			if (stack.is(Items.WATER_BUCKET)) return Fluids.WATER;
			if (stack.is(Items.LAVA_BUCKET)) return Fluids.LAVA;
			return null;
		}

		@Override
		public int getTankCapacity(int tank) {
			return BUCKET_VOLUME;
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			return containedFluid() == null;
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (containedFluid() != null || resource.isEmpty() || resource.getAmount() < BUCKET_VOLUME)
				return 0;
			Item filled = bucketFor(resource.getFluid());
			if (filled == null) return 0;
			if (action.execute()) stack = new ItemStack(filled);
			return BUCKET_VOLUME;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			FluidStack contained = getFluidInTank(0);
			if (contained.isEmpty() || !contained.isFluidEqual(resource)) return FluidStack.EMPTY;
			return drain((int) Math.min(Integer.MAX_VALUE, resource.getAmount()), action);
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			FluidStack contained = getFluidInTank(0);
			if (contained.isEmpty() || maxDrain < BUCKET_VOLUME) return FluidStack.EMPTY;
			if (action.execute()) stack = new ItemStack(Items.BUCKET);
			return contained;
		}

		private static Item bucketFor(Fluid fluid) {
			if (fluid.isSame(Fluids.WATER)) return Items.WATER_BUCKET;
			if (fluid.isSame(Fluids.LAVA)) return Items.LAVA_BUCKET;
			return null;
		}

	}

	/** Exposed for diagnostics: which items are known containers. */
	public static String describeRegisteredContainers() {
		return CONTAINERS.keySet().stream()
				.map(item -> BuiltInRegistries.ITEM.getKey(item).toString())
				.sorted()
				.toList()
				.toString();
	}

}
