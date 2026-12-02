package net.minecraftforge.fluids.capability;

import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;

/**
 * Forge's fluid handler contract.
 *
 * <p>Fabric's transfer API models the same thing as a {@code Storage<FluidVariant>} with
 * transactions; Porting Lib's tanks are written against that. This interface is kept
 * because the mod's own containers ({@code BaseTank}, {@code HexBrewWrapper}) implement
 * it directly, and it is the vocabulary the alchemy pot speaks. Adapters between the two
 * live in {@code FluidUtil}.
 */
public interface IFluidHandler {

	enum FluidAction {
		EXECUTE,
		SIMULATE;

		public boolean execute() {
			return this == EXECUTE;
		}

		public boolean simulate() {
			return this == SIMULATE;
		}
	}

	int getTanks();

	FluidStack getFluidInTank(int tank);

	int getTankCapacity(int tank);

	boolean isFluidValid(int tank, FluidStack stack);

	int fill(FluidStack resource, FluidAction action);

	FluidStack drain(FluidStack resource, FluidAction action);

	FluidStack drain(int maxDrain, FluidAction action);

}
