package net.minecraftforge.fluids;

import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.minecraft.world.item.ItemStack;

/**
 * Result of a container transfer attempt, mirroring Forge: success flag plus the item that
 * should replace the held stack and the fluid that actually moved.
 */
public class FluidActionResult {

	public static final FluidActionResult FAILURE = new FluidActionResult(false, ItemStack.EMPTY, FluidStack.EMPTY);

	private final boolean success;
	private final ItemStack result;
	private final FluidStack fluidStack;

	public FluidActionResult(ItemStack result) {
		this(true, result, FluidStack.EMPTY);
	}

	public FluidActionResult(ItemStack result, FluidStack fluidStack) {
		this(true, result, fluidStack);
	}

	private FluidActionResult(boolean success, ItemStack result, FluidStack fluidStack) {
		this.success = success;
		this.result = result;
		this.fluidStack = fluidStack;
	}

	public boolean isSuccess() {
		return success;
	}

	public ItemStack getResult() {
		return result;
	}

	public FluidStack getFluidStack() {
		return fluidStack;
	}

}
